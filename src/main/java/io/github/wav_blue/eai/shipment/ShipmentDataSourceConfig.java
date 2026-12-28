package io.github.wav_blue.eai.shipment;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 운송 DB 연결. 접속 정보는 application.yaml의 eai.shipment.datasource로 정한다.
 * defaultCandidate = false이므로 @Qualifier("shipment")를 붙인 곳에만 주입되고, 나머지는 자동 설정된 주문 DB를 사용한다.
 */
@Configuration(proxyBeanMethods = false)
class ShipmentDataSourceConfig {

	@Bean(defaultCandidate = false)
	@Qualifier("shipment")
	@ConfigurationProperties("eai.shipment.datasource")
	DataSourceProperties shipmentDataSourceProperties() {
		return new DataSourceProperties();
	}

	@Bean(defaultCandidate = false)
	@Qualifier("shipment")
	HikariDataSource shipmentDataSource(@Qualifier("shipment") DataSourceProperties properties) {
		HikariDataSource dataSource = properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
		dataSource.setPoolName("ShipmentPool");
		return dataSource;
	}

	@Bean(defaultCandidate = false)
	@Qualifier("shipment")
	JdbcTemplate shipmentJdbcTemplate(@Qualifier("shipment") HikariDataSource dataSource) {
		return new JdbcTemplate(dataSource);
	}
}
