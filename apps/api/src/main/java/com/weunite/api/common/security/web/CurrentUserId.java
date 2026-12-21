package com.weunite.api.common.security.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Injects the id of the authenticated user, read from the JWT {@code id} claim. Use it instead of
 * taking the caller's id from the path, a query parameter or the body: the token is the only
 * trusted source of identity.
 *
 * <p>The handler must only be reachable by authenticated callers (for example with
 * {@code @PreAuthorize("isAuthenticated()")}); an anonymous request is rejected with 401.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CurrentUserId {}
