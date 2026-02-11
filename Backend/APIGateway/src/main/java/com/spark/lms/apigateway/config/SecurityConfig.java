package com.spark.lms.apigateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import com.spark.lms.apigateway.filter.JwtAuthFilter;

@Configuration
public class SecurityConfig {

	private final JwtAuthFilter jwtAuthFilter;

	public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
		this.jwtAuthFilter = jwtAuthFilter;
	}

	@Bean
	public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {

		return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
				.cors(corsSpec -> corsSpec.configurationSource(corsConfigurationSource()))
				.authorizeExchange(auth -> auth

						// ============================
						// USER SERVICE (PUBLIC)
						// ============================
						.pathMatchers("/api/users/register", "/api/users/login").permitAll()
						.pathMatchers("/api/users/getUserProfile")
						.hasAnyAuthority("ROLE_ADMIN", "ROLE_TEACHER", "ROLE_STUDENT")

						// ============================
						// COURSE SERVICE SECURITY RULES
						// ============================

						// PUBLIC
						.pathMatchers(HttpMethod.GET, "/api/courses").permitAll()

						// ANY LOGGED-IN USER (STUDENT, TEACHER, ADMIN)
						.pathMatchers(HttpMethod.GET, "/api/courses/**")
						.hasAnyAuthority("ROLE_ADMIN", "ROLE_TEACHER", "ROLE_STUDENT")

						// STUDENT + ADMIN
						.pathMatchers("/api/courses/enrolledCourses").hasAnyAuthority("ROLE_STUDENT", "ROLE_ADMIN")
						// STUDENT + ADMIN → ENROLL IN A COURSE
						.pathMatchers(HttpMethod.POST, "/api/courses/enroll/**").hasAnyAuthority("ROLE_STUDENT", "ROLE_ADMIN")


						// TEACHER + ADMIN
						.pathMatchers(HttpMethod.POST, "/api/courses/addCourse")
						.hasAnyAuthority("ROLE_TEACHER", "ROLE_ADMIN")

						.pathMatchers(HttpMethod.PUT, "/api/courses/updateCourse/**")
						.hasAnyAuthority("ROLE_TEACHER", "ROLE_ADMIN")

						// ADMIN ONLY
						.pathMatchers(HttpMethod.DELETE, "/api/courses/deleteCourse/**").hasAuthority("ROLE_ADMIN")

						// ============================
						// ASSIGNMENT SERVICE SECURITY RULES
						// ============================
						// ANY LOGGED USER → get single assignment
						.pathMatchers(HttpMethod.GET, "/api/assignments/*")
						.hasAnyAuthority("ROLE_ADMIN", "ROLE_TEACHER", "ROLE_STUDENT")
						.pathMatchers(HttpMethod.POST, "/api/assignments/**")
						.hasAnyAuthority("ROLE_ADMIN", "ROLE_TEACHER")

						// TEACHER ONLY → create assignment
						.pathMatchers(HttpMethod.POST, "/api/assignments/create").hasAuthority("ROLE_TEACHER")
						// ANY LOGGED USER → list by course
						.pathMatchers(HttpMethod.GET, "/api/assignments/by-course/*")
						.hasAnyAuthority("ROLE_ADMIN", "ROLE_TEACHER", "ROLE_STUDENT")
						// ADMIN + TEACHER → list all assignments
						.pathMatchers(HttpMethod.GET, "/api/assignments").hasAnyAuthority("ROLE_ADMIN")
						// ADMIN + TEACHER → delete assignment
						.pathMatchers(HttpMethod.DELETE, "/api/assignments/*").hasAnyAuthority("ROLE_ADMIN")

						// ============================
						// SUBMISSION SERVICE SECURITY RULES
						// ============================
						// STUDENT ONLY → submit assignment
						.pathMatchers(HttpMethod.POST, "/api/submissions/newSubmission").hasAuthority("ROLE_STUDENT")
						// ADMIN + TEACHER → list all submissions
						.pathMatchers(HttpMethod.GET, "/api/submissions").hasAnyAuthority("ROLE_ADMIN", "ROLE_TEACHER")
						// ADMIN + TEACHER → list by assignment
						.pathMatchers(HttpMethod.GET, "/api/submissions/by-assignment/*")
						.hasAnyAuthority("ROLE_ADMIN", "ROLE_TEACHER")
						// ADMIN + TEACHER → get or delete submission by id
						.pathMatchers("/api/submissions/*").hasAnyAuthority("ROLE_ADMIN", "ROLE_TEACHER")
						// ============================
						// FILE SERVICE (PUBLIC)
						// ============================
						.pathMatchers("/files/**").permitAll()

						// ============================
						// ALL OTHER ENDPOINTS → REQUIRE AUTH
						// ============================
						.anyExchange().authenticated())
				.addFilterAt(jwtAuthFilter, SecurityWebFiltersOrder.AUTHENTICATION).build();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowCredentials(true);
		config.addAllowedOrigin("http://localhost:3000"); // React
		config.addAllowedHeader("*");
		config.addAllowedMethod("*");

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}
}
