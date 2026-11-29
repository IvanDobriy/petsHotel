package ru.otus.ai.danilchenko.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.common.exception.ConflictException;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.user.dto.UserRequest;
import ru.otus.ai.danilchenko.user.dto.UserResponse;

@Service
@Transactional
@RequiredArgsConstructor
public class UserService {
    private final UserRepository repository;
    private final UserMapper mapper;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResponse<UserResponse> findAll(int page, int size) {
        var users = repository.findAll(size, (long) page * size).stream().map(mapper::toResponse).toList();
        return new PageResponse<>(users, page, size, repository.count());
    }

    @Transactional(readOnly = true)
    public UserResponse findById(long id) {
        return mapper.toResponse(requireUser(id));
    }

    public UserResponse create(UserRequest request) {
        requireAvailableEmail(request.email());
        return mapper.toResponse(repository.save(mapper.toUser(request, null)));
    }

    public UserResponse update(long id, UserRequest request) {
        User current = requireUser(id);
        if (!current.email().equals(request.email())) {
            requireAvailableEmail(request.email());
        }
        return mapper.toResponse(repository.save(mapper.toUser(request, id)));
    }

    public void delete(long id) {
        if (!repository.deleteById(id)) {
            throw new NotFoundException("User %d not found".formatted(id));
        }
    }

    private User requireUser(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("User %d not found".formatted(id)));
    }

    private void requireAvailableEmail(String email) {
        if (repository.existsByEmail(email)) {
            throw new ConflictException("Email already exists");
        }
    }
}
