package ma.emsi.banque;

import org.glassfish.jersey.server.ResourceConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MyConfig {
    @Bean
    public ResourceConfig resourceConfig() {
        return new ResourceConfig()
                .property("jersey.config.server.response.setStatusOverSendError", true)
                .register(CompteRestJaxRSAPI.class);
    }
}

