package microarch.delivery.config;

import microarch.delivery.core.domain.services.DispatchService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DispatchConfig {
  @Bean
  public DispatchService dispatchService() {
    return new DispatchService();
  }
}
