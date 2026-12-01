package com.project.riverbed.domain.player;

import com.project.riverbed.domain.player.controller.PlayerRegistrationController;
import com.project.riverbed.domain.player.dto.PlayerRegistrationRequest;
import com.project.riverbed.domain.player.dto.PlayerRegistrationResponse;
import com.project.riverbed.domain.player.exception.EmailAlreadyExistsException;
import com.project.riverbed.domain.player.facade.PlayerFacade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlayerRegistrationController.class)
class PlayerRegistrationControllerUnitTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlayerFacade playerFacade;

    @Test
    @DisplayName("Deve utilizar exclusivamente PlayerFacade ao cadastrar jogador")
    void shouldUsePlayerFacadeToRegisterPlayer() throws Exception {
        UUID createdId = UUID.randomUUID();
        when(playerFacade.register(any(PlayerRegistrationRequest.class)))
                .thenReturn(new PlayerRegistrationResponse(createdId));

        mockMvc.perform(post("/poker/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nome": "Jogador Fachada",
                                    "email": "fachada@example.com",
                                    "senha": "password123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(createdId.toString()));

        verify(playerFacade).register(new PlayerRegistrationRequest(
                "Jogador Fachada",
                "fachada@example.com",
                "password123"
        ));
    }

    @Test
    @DisplayName("Deve retornar 409 quando PlayerFacade lançar EmailAlreadyExistsException")
    void shouldReturnConflictWhenFacadeThrowsEmailAlreadyExists() throws Exception {
        when(playerFacade.register(any(PlayerRegistrationRequest.class)))
                .thenThrow(new EmailAlreadyExistsException("E-mail já cadastrado no sistema"));

        mockMvc.perform(post("/poker/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nome": "Jogador Fachada",
                                    "email": "fachada@example.com",
                                    "senha": "password123"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("E-mail já cadastrado no sistema"));
    }
}
