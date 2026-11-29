package com.securelawyercloud.service;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import static org.assertj.core.api.Assertions.*;

class ProfilePhotoServiceTest {
    @Test void rejectsOversizeAndNonImages() {
        var service=new ProfilePhotoService();
        assertThatThrownBy(()->service.normalize(new MockMultipartFile("file",new byte[2*1024*1024+1])))
            .isInstanceOf(com.securelawyercloud.exception.ApiException.class);
        assertThatThrownBy(()->service.normalize(new MockMultipartFile("file","<svg onload='x'/>".getBytes())))
            .isInstanceOf(com.securelawyercloud.exception.ApiException.class);
    }
    @Test void productionEligibilityFailsClosed() {
        assertThat(new PendingCaseEligibility().mayReview("CI_101","LI_01","CA_001")).isFalse();
    }
}
