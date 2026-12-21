package com.weunite.api.common.security.web;

import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registers the {@link CurrentUserId} argument resolver with Spring MVC. */
@Configuration
public class CurrentUserIdWebConfig implements WebMvcConfigurer {

  private final CurrentUserIdArgumentResolver currentUserIdArgumentResolver;

  public CurrentUserIdWebConfig(CurrentUserIdArgumentResolver currentUserIdArgumentResolver) {
    this.currentUserIdArgumentResolver = currentUserIdArgumentResolver;
  }

  @Override
  public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
    resolvers.add(currentUserIdArgumentResolver);
  }
}
