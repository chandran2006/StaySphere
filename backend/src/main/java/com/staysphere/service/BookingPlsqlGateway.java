package com.staysphere.service;

import com.staysphere.exception.RoomNotAvailableException;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.SqlOutParameter;
import org.springframework.jdbc.core.SqlParameter;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Component;

import java.sql.Types;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Database-side booking entry point.
 *
 * <p>Enabled with {@code staysphere.booking.plsql-enabled=true} (Oracle only). The
 * procedure owns the transaction, the overlap check under row lock and the seasonal
 * tariff snapshot; exceptions it raises (ORA-20001 E_ROOM_NOT_AVAILABLE) are translated
 * into {@link RoomNotAvailableException} so the REST layer returns HTTP 409.</p>
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "staysphere.booking.plsql-enabled", havingValue = "true")
public class BookingPlsqlGateway {

    private static final int E_ROOM_NOT_AVAILABLE_CODE = 20001;

    private final JdbcTemplate jdbcTemplate;

    public Long bookRoom(Long guestId, Long roomId, LocalDate checkIn, LocalDate checkOut,
                         int adults, int children, String specialRequests) {
        SimpleJdbcCall call = new SimpleJdbcCall(jdbcTemplate)
                .withProcedureName("BOOK_ROOM")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(
                        new SqlParameter("P_GUEST_ID", Types.NUMERIC),
                        new SqlParameter("P_ROOM_ID", Types.NUMERIC),
                        new SqlParameter("P_CHECK_IN", Types.DATE),
                        new SqlParameter("P_CHECK_OUT", Types.DATE),
                        new SqlParameter("P_ADULTS", Types.NUMERIC),
                        new SqlParameter("P_CHILDREN", Types.NUMERIC),
                        new SqlParameter("P_SPECIAL_REQUESTS", Types.VARCHAR),
                        new SqlOutParameter("P_BOOKING_ID", Types.NUMERIC));

        Map<String, Object> params = new HashMap<>();
        params.put("P_GUEST_ID", guestId);
        params.put("P_ROOM_ID", roomId);
        params.put("P_CHECK_IN", java.sql.Date.valueOf(checkIn));
        params.put("P_CHECK_OUT", java.sql.Date.valueOf(checkOut));
        params.put("P_ADULTS", adults);
        params.put("P_CHILDREN", children);
        params.put("P_SPECIAL_REQUESTS", specialRequests);

        try {
            Map<String, Object> result = call.execute(params);
            Object id = result.get("P_BOOKING_ID");
            if (id == null) {
                throw new IllegalStateException("BOOK_ROOM returned no booking id");
            }
            return ((Number) id).longValue();
        } catch (DataAccessException ex) {
            Throwable cause = ex.getRootCause();
            if (cause instanceof java.sql.SQLException sqlEx
                    && sqlEx.getErrorCode() == E_ROOM_NOT_AVAILABLE_CODE) {
                throw new RoomNotAvailableException(sqlEx.getMessage());
            }
            throw ex;
        }
    }
}
