package io.github.wav_blue.eai.order;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class OrderRepository {

	private final JdbcTemplate jdbcTemplate;

	/** 규칙에 맞는 ORDER_ID 중 가장 큰 값. 없으면 null */
	public String findLastOrderId(String applicantKey) {
		return jdbcTemplate.queryForObject("""
				SELECT MAX(ORDER_ID)
				  FROM ORDER_TB
				 WHERE APPLICANT_KEY = ?
				   AND REGEXP_LIKE(ORDER_ID, '^[A-Z][0-9]{3}$')
				""", String.class, applicantKey);
	}

	public void saveAll(List<Order> orders) {
		jdbcTemplate.batchUpdate("""
				INSERT INTO ORDER_TB
				       (ORDER_ID, APPLICANT_KEY, USER_ID, ITEM_ID, NAME, ADDRESS, ITEM_NAME, PRICE, STATUS)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
				""", orders.stream().map(this::toRow).toList());
	}

	/** 상태가 statuses 중 하나인 주문. 상태는 하나 이상 지정해야 한다. */
	public List<Order> findByStatus(String applicantKey, OrderStatus... statuses) {
		List<Object> params = new ArrayList<>();
		params.add(applicantKey);
		for (OrderStatus status : statuses) {
			params.add(status.name());
		}
		return jdbcTemplate.query("""
				SELECT ORDER_ID, APPLICANT_KEY, USER_ID, ITEM_ID, NAME, ADDRESS, ITEM_NAME, PRICE, STATUS
				  FROM ORDER_TB
				 WHERE APPLICANT_KEY = ?
				   AND STATUS IN (%s)
				 ORDER BY ORDER_ID
				""".formatted(String.join(", ", Collections.nCopies(statuses.length, "?"))), (rs, rowNum) -> new Order(rs.getString("ORDER_ID"), rs.getString("APPLICANT_KEY"),
				rs.getString("USER_ID"), rs.getString("ITEM_ID"), rs.getString("NAME"), rs.getString("ADDRESS"),
				rs.getString("ITEM_NAME"), rs.getString("PRICE"), OrderStatus.valueOf(rs.getString("STATUS"))),
				params.toArray());
	}

	/**
	 * 현재 상태가 from인 주문만 to로 바꾼다.
	 * @return 변경한 건수. 이미 다른 상태로 바뀌었으면 0
	 */
	public int updateStatus(String orderId, String applicantKey, OrderStatus from, OrderStatus to) {
		return jdbcTemplate.update("""
				UPDATE ORDER_TB
				   SET STATUS = ?
				 WHERE ORDER_ID = ?
				   AND APPLICANT_KEY = ?
				   AND STATUS = ?
				""", to.name(), orderId, applicantKey, from.name());
	}

	private Object[] toRow(Order order) {
		return new Object[] {
				order.orderId(), order.applicantKey(), order.userId(), order.itemId(), order.name(),
				order.address(), order.itemName(), order.price(), order.status().name()
		};
	}
}
