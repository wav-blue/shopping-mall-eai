package io.github.wav_blue.eai.shipment;

import io.github.wav_blue.eai.entity.Shipment;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.RecoverableDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * 운송 DB를 사용한다. 연결에 실패하면 {@link ShipmentConnectionException}을 던진다.
 */
@Repository
public class ShipmentRepository {

	private final JdbcTemplate jdbcTemplate;

	public ShipmentRepository(@Qualifier("shipment") JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	/** 규칙에 맞는 SHIPMENT_ID 중 가장 큰 값. 없으면 null */
	public String findLastShipmentId(String applicantKey) {
		try {
			return jdbcTemplate.queryForObject("""
					SELECT MAX(SHIPMENT_ID)
					  FROM SHIPMENT_TB
					 WHERE APPLICANT_KEY = ?
					   AND REGEXP_LIKE(SHIPMENT_ID, '^[A-Z][0-9]{3}$')
					""", String.class, applicantKey);
		}
		catch (DataAccessResourceFailureException | RecoverableDataAccessException e) {
			throw new ShipmentConnectionException(e);
		}
	}

	public boolean existsByOrderId(String applicantKey, String orderId) {
		try {
			return jdbcTemplate.queryForObject("""
					SELECT COUNT(*)
					  FROM SHIPMENT_TB
					 WHERE APPLICANT_KEY = ?
					   AND ORDER_ID = ?
					""", Integer.class, applicantKey, orderId) > 0;
		}
		catch (DataAccessResourceFailureException | RecoverableDataAccessException e) {
			throw new ShipmentConnectionException(e);
		}
	}

	public void save(Shipment shipment) {
		try {
			jdbcTemplate.update("""
					INSERT INTO SHIPMENT_TB
					       (SHIPMENT_ID, APPLICANT_KEY, ORDER_ID, ITEM_ID, ADDRESS)
					VALUES (?, ?, ?, ?, ?)
					""", shipment.shipmentId(), shipment.applicantKey(), shipment.orderId(), shipment.itemId(),
					shipment.address());
		}
		catch (DataAccessResourceFailureException | RecoverableDataAccessException e) {
			throw new ShipmentConnectionException(e);
		}
	}
}
