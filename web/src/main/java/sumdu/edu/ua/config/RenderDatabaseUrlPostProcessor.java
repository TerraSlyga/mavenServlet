package sumdu.edu.ua.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * Автоматично перетворює формати URL баз даних Render (postgres:// або postgresql://)
 * у стандартний формат JDBC (jdbc:postgresql://host:port/dbname), якщо передано не-JDBC URL.
 */
@Configuration
public class RenderDatabaseUrlPostProcessor {

    @Bean
    public static BeanFactoryPostProcessor renderJdbcUrlNormalizer() {
        return beanFactory -> {
            ConfigurableEnvironment env = beanFactory.getBean(ConfigurableEnvironment.class);
            String rawUrl = env.getProperty("spring.datasource.url");
            if (rawUrl != null && (rawUrl.startsWith("postgres://") || rawUrl.startsWith("postgresql://"))) {
                URI uri = URI.create(rawUrl);
                int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                String jdbcUrl = "jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath();
                if (uri.getQuery() != null && !uri.getQuery().isBlank()) {
                    jdbcUrl += "?" + uri.getQuery();
                }

                Map<String, Object> overrides = new HashMap<>();
                overrides.put("spring.datasource.url", jdbcUrl);

                String userInfo = uri.getUserInfo();
                if (userInfo != null && userInfo.contains(":")) {
                    String[] parts = userInfo.split(":", 2);
                    String currentUsername = env.getProperty("spring.datasource.username");
                    String currentPassword = env.getProperty("spring.datasource.password");
                    if (currentUsername == null || currentUsername.isBlank() || "mpf_user".equals(currentUsername)) {
                        overrides.put("spring.datasource.username", parts[0]);
                    }
                    if (currentPassword == null || currentPassword.isBlank() || "mpf_pass".equals(currentPassword)) {
                        overrides.put("spring.datasource.password", parts[1]);
                    }
                }

                env.getPropertySources().addFirst(new MapPropertySource("renderJdbcUrlOverrides", overrides));
            }
        };
    }
}
