package ru.otus.ai.danilchenko.pet;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;

@Repository
@RequiredArgsConstructor
public class JdbcPetRepository implements PetRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private final PetRowMapper rowMapper = new PetRowMapper();

    @Override
    public Optional<Pet> findById(long id) {
        return jdbc.query(PetSql.FIND_BY_ID, Map.of("id", id), rowMapper).stream().findFirst();
    }

    @Override
    public List<Pet> findAll(int limit, long offset) {
        return jdbc.query(PetSql.FIND_ALL, Map.of("limit", limit, "offset", offset), rowMapper);
    }

    @Override
    public long count() {
        return jdbc.queryForObject(PetSql.COUNT, Map.of(), Long.class);
    }

    @Override
    public boolean deleteById(long id) {
        return jdbc.update(PetSql.DELETE, Map.of("id", id)) > 0;
    }

    @Override
    public boolean existsById(long id) {
        return jdbc.queryForObject(PetSql.EXISTS, Map.of("id", id), Boolean.class);
    }

    @Override
    public boolean existsByOwnerPhoneAndName(String ownerPhone, String name) {
        return jdbc.queryForObject(PetSql.EXISTS_BY_OWNER_PHONE_AND_NAME, Map.of("ownerPhone", ownerPhone, "name", name), Boolean.class);
    }

    @Override
    public Optional<Pet> lockById(long id) {
        return jdbc.query(PetSql.LOCK_BY_ID, Map.of("id", id), rowMapper).stream().findFirst();
    }

    @Override
    public Pet save(Pet entity) {
        var parameters = new MapSqlParameterSource()
                .addValue("ownerId", entity.ownerId())
                .addValue("ownerName", entity.ownerName())
                .addValue("ownerPhone", entity.ownerPhone())
                .addValue("name", entity.name())
                .addValue("species", entity.species().name())
                .addValue("breed", entity.breed())
                .addValue("birthDate", entity.birthDate())
                .addValue("notes", entity.notes());

        if (entity.id() == null) {
            var keyHolder = new GeneratedKeyHolder();
            jdbc.update(PetSql.INSERT, parameters, keyHolder, new String[]{"id"});
            return findById(keyHolder.getKey().longValue()).orElseThrow();
        }

        parameters.addValue("id", entity.id());
        return jdbc.query(PetSql.UPDATE, parameters, rowMapper).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Pet %d not found".formatted(entity.id())));
    }
}
