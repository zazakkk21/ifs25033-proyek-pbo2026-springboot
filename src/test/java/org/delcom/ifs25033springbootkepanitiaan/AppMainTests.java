package org.delcom.ifs25033springbootkepanitiaan;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.mockito.Mockito.mockStatic;

class AppMainTests {

    @Test
    void mainLoadsEnvironmentAndStartsSpringWithTheProvidedArguments() throws Exception {
        String[] args = {"--spring.main.web-application-type=none"};
        try (MockedStatic<DotEnv> dotEnv = mockStatic(DotEnv.class);
             MockedStatic<SpringApplication> spring = mockStatic(SpringApplication.class)) {

            App.main(args);

            dotEnv.verify(DotEnv::load);
            spring.verify(() -> SpringApplication.run(App.class, args));
        }
    }
}
