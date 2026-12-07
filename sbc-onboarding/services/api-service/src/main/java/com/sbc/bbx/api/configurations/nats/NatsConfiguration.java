package com.sbc.bbx.api.configurations.nats;
//Tạo @Bean Connection kết nối NATS (server, timeout, reconnect...). Có @PreDestroy đóng connection khi tắt app (giữ từ practise/)
import io.nats.client.Connection;
import io.nats.client.ErrorListener;
import io.nats.client.Nats;
import io.nats.client.Options;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.owasp.esapi.ESAPI;
import org.owasp.esapi.Logger;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(NatsConfigurationProperties.class)
@ConditionalOnProperty(prefix = "nats", name = "enabled", havingValue = "true")
public class NatsConfiguration {

  private static final Logger logger = ESAPI.getLogger(NatsConfiguration.class);

  private final NatsConfigurationProperties natsConfigs;

  private Connection connection;

  @Bean
  public Connection natsConnection() throws IOException, InterruptedException {
    Options options =
            new Options.Builder()
                    .server(natsConfigs.getUrl())
                    .connectionListener(
                            (conn, event) ->
                                    logger.info(Logger.EVENT_SUCCESS, "Connection Event: " + event))
                    .errorListener(new CustomErrorListener())
                    .connectionName("api-service-nats")
                    .connectionTimeout(Duration.ofSeconds(natsConfigs.getTimeout()))
                    .pingInterval(Duration.ofSeconds(natsConfigs.getPingInterval()))
                    .socketReadTimeoutMillis((int) Duration.ofSeconds(natsConfigs.getReadTimeout()).toMillis())
                    .socketWriteTimeout(Duration.ofSeconds(natsConfigs.getWriteTimeout()))
                    .maxPingsOut(natsConfigs.getMaxPingsOut())
                    .reconnectWait(Duration.ofSeconds(natsConfigs.getReconnectWait()))
                    .maxReconnects(natsConfigs.getMaxReconnects())
                    .reconnectBufferSize(natsConfigs.getReconnectBufferSize())
                    .reportNoResponders()
                    .useTimeoutException()
                    .build();

    this.connection = Nats.connect(options);
    return connection;
  }

  @PreDestroy
  public void closeConnection() {
    try {
      if (connection != null && connection.getStatus() != Connection.Status.CLOSED) {
        connection.close();
        logger.info(Logger.EVENT_SUCCESS, "Connection closed successfully");
      }
    } catch (Exception e) {
      logger.error(Logger.EVENT_FAILURE, "Failed to close connection: " + e.getMessage());
    }
  }

  static class CustomErrorListener implements ErrorListener {

    @Override
    public void errorOccurred(Connection conn, String error) {
      logger.error(Logger.EVENT_FAILURE, "Error Occurred: " + error);
    }

    @Override
    public void exceptionOccurred(Connection conn, Exception exp) {
      logger.error(Logger.EVENT_FAILURE, "Exception Occurred: " + exp);
    }
  }
}