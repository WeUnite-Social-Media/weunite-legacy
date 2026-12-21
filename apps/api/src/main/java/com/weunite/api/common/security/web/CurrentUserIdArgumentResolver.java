package com.weunite.api.common.security.web;

import com.weunite.api.common.security.service.AuthenticatedUserService;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Resolves {@link CurrentUserId} parameters from the JWT of the current request. */
@Component
public class CurrentUserIdArgumentResolver implements HandlerMethodArgumentResolver {

  static {
    // The id comes from the token, so it is not a request parameter in the OpenAPI docs.
    SpringDocUtils.getConfig().addAnnotationsToIgnore(CurrentUserId.class);
  }

  private final AuthenticatedUserService authenticatedUserService;

  public CurrentUserIdArgumentResolver(AuthenticatedUserService authenticatedUserService) {
    this.authenticatedUserService = authenticatedUserService;
  }

  @Override
  public boolean supportsParameter(MethodParameter parameter) {
    return parameter.hasParameterAnnotation(CurrentUserId.class)
        && Long.class.equals(parameter.getParameterType());
  }

  @Override
  public Long resolveArgument(
      MethodParameter parameter,
      ModelAndViewContainer mavContainer,
      NativeWebRequest webRequest,
      WebDataBinderFactory binderFactory) {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    Jwt jwt =
        authentication != null && authentication.getPrincipal() instanceof Jwt token ? token : null;
    return authenticatedUserService.requireUserId(jwt);
  }
}
