package ru.otus.ai.danilchenko.wallet;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CatalogRepository {
    private static final RowMapper<HotelService> MAPPER = (rs, row) -> new HotelService(rs.getLong("id"),
            rs.getString("name"), rs.getString("description"), rs.getBigDecimal("price"), rs.getString("currency"),
            rs.getBoolean("active"), rs.getBoolean("booking_required"));

    private final NamedParameterJdbcTemplate jdbc;

    public List<HotelService> active() {
        return jdbc.query(CatalogSql.ACTIVE, MAPPER);
    }

    Optional<HotelService> lock(long id) {
        return jdbc.query(CatalogSql.LOCK, Map.of("id", id), MAPPER).stream().findFirst();
    }

    public Optional<HotelService> save(Long id, ServiceRequest request) {
        var params = new MapSqlParameterSource()
                .addValue("name", request.name()).addValue("description", request.description())
                .addValue("price", request.price()).addValue("currency", request.currency())
                .addValue("active", request.active()).addValue("bookingRequired", request.bookingRequired())
                .addValue("id", id);
        return jdbc.query(id == null ? CatalogSql.INSERT : CatalogSql.UPDATE, params, MAPPER).stream().findFirst();
    }
}
