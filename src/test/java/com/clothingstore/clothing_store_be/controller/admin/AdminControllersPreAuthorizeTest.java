package com.clothingstore.clothing_store_be.controller.admin;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.ClassUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AdminControllersPreAuthorizeTest {

    private static final Set<String> METHOD_LEVEL_ACCESS_ANNOTATIONS = Set.of(
            "org.springframework.security.access.prepost.PreAuthorize",
            "org.springframework.security.access.annotation.Secured",
            "jakarta.annotation.security.PermitAll",
            "jakarta.annotation.security.RolesAllowed",
            "jakarta.annotation.security.DenyAll");

    private static List<Class<?>> findAdminRestControllers() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        return scanner.findCandidateComponents(AdminControllersPreAuthorizeTest.class.getPackageName()).stream()
                .map(BeanDefinition::getBeanClassName)
                .<Class<?>>map(className -> ClassUtils.resolveClassName(className, AdminControllersPreAuthorizeTest.class.getClassLoader()))
                .toList();
    }

    @Test
    void adminPackageContainsRestControllers() {
        assertThat(findAdminRestControllers()).contains(AdminAccountController.class);
    }

    @Test
    void everyAdminRestControllerRequiresTheAdminRoleAtClassLevel() {
        assertThat(findAdminRestControllers()).allSatisfy(controller -> assertThat(
                Optional.ofNullable(controller.getAnnotation(PreAuthorize.class)).map(PreAuthorize::value))
                .as("class-level @PreAuthorize on %s", controller.getName())
                .contains(SecurityConstants.HAS_ROLE_ADMIN));
    }

    @Test
    void everyAdminRestControllerIsMappedUnderTheAdminPath() {
        assertThat(findAdminRestControllers()).allSatisfy(controller -> {
            RequestMapping requestMapping = controller.getAnnotation(RequestMapping.class);
            assertThat(requestMapping).as("class-level @RequestMapping on %s", controller.getName()).isNotNull();
            List<String> paths = Arrays.stream(new String[][]{requestMapping.value(), requestMapping.path()})
                    .flatMap(Arrays::stream)
                    .toList();
            assertThat(paths).as("class-level paths of %s", controller.getName())
                    .isNotEmpty()
                    .allSatisfy(path -> assertThat(path).startsWith(SecurityConstants.ADMIN_PATH));
        });
    }

    @Test
    void noAdminHandlerMethodOverridesTheClassLevelAccessRule() {
        assertThat(findAdminRestControllers()).allSatisfy(controller -> {
            for (Method method : controller.getDeclaredMethods()) {
                List<String> accessAnnotations = Arrays.stream(method.getAnnotations())
                        .map(Annotation::annotationType)
                        .map(Class::getName)
                        .filter(METHOD_LEVEL_ACCESS_ANNOTATIONS::contains)
                        .toList();
                assertThat(accessAnnotations).as("access annotations on %s#%s", controller.getName(), method.getName())
                        .isEmpty();
            }
        });
    }
}
