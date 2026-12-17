package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.GlobalExceptionHandler;
import microarch.delivery.core.application.commands.CreateCourierCommand;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
import microarch.delivery.core.application.commands.MoveCourierCommandHandler;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQuery;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQueryHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.UUID;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HttpErrorsTest {
    private final CreateCourierCommandHandler createCourierHandler = mock(CreateCourierCommandHandler.class);
    private final MoveCourierCommandHandler moveCourierHandler = mock(MoveCourierCommandHandler.class);
    private final GetNotCompletedOrdersQueryHandler getOrdersHandler = mock(GetNotCompletedOrdersQueryHandler.class);
    private final LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(
                        new CreateCourierController(createCourierHandler),
                        new MoveCourierController(moveCourierHandler),
                        new GetOrdersController(getOrdersHandler))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @AfterEach
    void closeValidator() {
        validator.close();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"x\":5}", "{\"x\":5,\"y\":null}"})
    void shouldReturnJsonBadRequestWhenValidationFails(String body) throws Exception {
        // Act / Assert
        mvc.perform(post("/api/v1/couriers/{courierId}/move", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(not(emptyOrNullString())));
        verifyNoInteractions(moveCourierHandler);
    }

    @Test
    void shouldReturnJsonBadRequestWhenUuidIsInvalid() throws Exception {
        // Act / Assert
        mvc.perform(post("/api/v1/couriers/not-a-uuid/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"x\":5,\"y\":6}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(not(emptyOrNullString())));
        verifyNoInteractions(moveCourierHandler);
    }

    @Test
    void shouldReturnJsonBadRequestWhenJsonIsMalformed() throws Exception {
        // Act / Assert
        mvc.perform(post("/api/v1/couriers/{courierId}/move", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"x\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(not(emptyOrNullString())));
        verifyNoInteractions(moveCourierHandler);
    }

    @Test
    void shouldReturnJsonBadRequestWhenCommandCreationFails() throws Exception {
        // Act / Assert
        mvc.perform(post("/api/v1/couriers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(not(emptyOrNullString())));
        verifyNoInteractions(createCourierHandler);
    }

    @Test
    void shouldReturnJsonConflictWhenHandlerReturnsFailure() throws Exception {
        // Arrange
        when(createCourierHandler.handle(any(CreateCourierCommand.class)))
                .thenReturn(Result.failure(Error.of("courier.conflict", "Не удалось создать курьера")));

        // Act / Assert
        mvc.perform(post("/api/v1/couriers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Иван\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("Не удалось создать курьера"));
    }

    @Test
    void shouldReturnJsonServerErrorWhenQueryReturnsFailure() throws Exception {
        // Arrange
        when(getOrdersHandler.handle(any(GetNotCompletedOrdersQuery.class)))
                .thenReturn(Result.failure(Error.of("internal", "Технические подробности")));

        // Act / Assert
        mvc.perform(get("/api/v1/orders/active"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("Внутренняя ошибка сервиса"));
    }

    @Test
    void shouldNotExposeUnexpectedExceptionDetails() throws Exception {
        // Arrange
        when(createCourierHandler.handle(any(CreateCourierCommand.class)))
                .thenThrow(new IllegalStateException("Технические подробности"));

        // Act / Assert
        mvc.perform(post("/api/v1/couriers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Иван\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("Внутренняя ошибка сервиса"));
    }
}
