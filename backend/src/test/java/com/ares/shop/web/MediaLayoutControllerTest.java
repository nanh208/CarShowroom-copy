package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.SettingRepo;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MediaLayoutControllerTest {
    private final SettingRepo settings = mock(SettingRepo.class);
    private final MediaLayoutController controller = new MediaLayoutController(settings);
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    private void login(Enums.Role role) { User user = new User(); user.role = role; SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null, List.of())); }
    @Test void onlyAdminCanWrite() {
        assertThrows(ApiException.class, () -> controller.save("v1:hero:left", Map.of()));
        login(Enums.Role.USER);
        assertThrows(ApiException.class, () -> controller.save("v1:hero:left", Map.of()));
        verify(settings, never()).save(any());
    }
    @Test void savesOnlyValidatedPresentationFields() throws Exception {
        login(Enums.Role.ADMIN);
        var value = controller.save("v1:hero:left", Map.of("src", "/uploads/new-photo.jpg", "x", 170, "y", -5, "fit", "contain", "ratio", "3/2", "height", 320));
        assertEquals(100, value.get("x")); assertEquals(0, value.get("y")); assertEquals("contain", value.get("fit"));
        var saved = ArgumentCaptor.forClass(AppSetting.class); verify(settings).save(saved.capture());
        assertEquals("media.layout.v1:hero:left", saved.getValue().k);
    }
    @Test void rejectsUnsafeSourcesKeysAndRatios() {
        login(Enums.Role.ADMIN);
        assertThrows(ApiException.class, () -> controller.save("v1:hero:left", Map.of("src", "javascript:alert(1)")));
        assertThrows(ApiException.class, () -> controller.save("v1:hero:left", Map.of("src", "/uploads/../secret")));
        assertThrows(ApiException.class, () -> controller.save("../private", Map.of()));
        assertThrows(ApiException.class, () -> controller.save("v1:hero:left", Map.of("ratio", "300/1")));
    }
    @Test void publicReadDoesNotExposeUnrelatedSettings() {
        AppSetting image = new AppSetting(); image.k = "media.layout.v2:hero"; image.v = "{\"fit\":\"cover\",\"x\":50}";
        AppSetting privateSetting = new AppSetting(); privateSetting.k = "internal"; privateSetting.v = "do-not-publish";
        when(settings.findAll()).thenReturn(List.of(image, privateSetting));
        assertEquals(Set.of("v2:hero"), controller.list().keySet());
    }
}
