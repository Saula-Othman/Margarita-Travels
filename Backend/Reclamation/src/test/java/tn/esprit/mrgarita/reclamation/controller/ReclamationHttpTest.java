package tn.esprit.mrgarita.reclamation.controller;

import tn.esprit.mrgarita.reclamation.client.BookingClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(ReclamationHttpTest.SignatureJwt.class)
class ReclamationHttpTest {
    private static final String RACINE = "/api/reclamations";
    private static final String DEMANDE = """
            {"sujet":"Demande de remboursement","description":"Erreur sur le montant","categorie":"PAIEMENT"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper json;

    @Autowired
    private KeyPair cleJwt;

    @MockitoBean
    private BookingClient booking;

    @Test
    void controleLesRolesLesProprietairesEtLesTransitions() throws Exception {
        var client = compte("client-a", "CLIENT");
        var autre = compte("client-b", "CLIENT");
        var agent = compte("agent-a", "AGENT");
        String detail = RACINE + "/" + creer(client);

        mvc.perform(get(detail)).andExpect(status().isUnauthorized());
        mvc.perform(get(detail).with(autre)).andExpect(status().isForbidden());
        mvc.perform(get(detail + "/reponses").with(autre)).andExpect(status().isForbidden());
        mvc.perform(get(RACINE + "/me").with(autre)).andExpect(jsonPath("$.totalElements").value(0));
        modifierStatut(detail, client, "EN_COURS").andExpect(status().isForbidden());
        modifierStatut(detail, agent, "RESOLUE").andExpect(status().isConflict());
        modifierStatut(detail, agent, "EN_COURS").andExpect(status().isOk());
        mvc.perform(delete(detail).with(client)).andExpect(status().isConflict());

        mvc.perform(post(detail + "/reponses").with(agent).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Nous vérifions votre demande.\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.auteurId").value("agent-a"));
        mvc.perform(get(detail + "/reponses").with(client))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].message").value("Nous vérifions votre demande."));
        modifierStatut(detail, agent, "RESOLUE")
                .andExpect(status().isOk()).andExpect(jsonPath("$.dateResolution").isNotEmpty());
        modifierStatut(detail, agent, "EN_COURS").andExpect(status().isConflict());
    }

    @Test
    void modifieFiltreEtSupprimeUneReclamationEnAttente() throws Exception {
        var client = compte("client-crud", "CLIENT");
        var agent = compte("agent-crud", "AGENT");
        String detail = RACINE + "/" + creer(client);
        mvc.perform(put(detail).with(client).contentType(MediaType.APPLICATION_JSON)
                        .content(DEMANDE.replace("Demande de remboursement", "Demande actualisée")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sujet").value("Demande actualisée"));
        mvc.perform(patch(detail + "/priorite").with(agent).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priorite\":\"HAUTE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.priorite").value("HAUTE"));
        mvc.perform(get(RACINE + "/filtre").param("priorite", "HAUTE").param("sujet", "actualisée").with(client))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(delete(detail).with(client)).andExpect(status().isNoContent());
        mvc.perform(get(detail).with(client)).andExpect(status().isNotFound());
    }

    @Test
    void exposeLeMemeTicketSurLesDeuxContrats() throws Exception {
        var client = compte("client-ticket", "CLIENT");
        var agent = compte("agent-ticket", "AGENT");

        String corps = mvc.perform(post("/tickets").with(client).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"Demande de confirmation\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(corps).get("id").asLong();

        mvc.perform(get("/tickets/" + id).with(client))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.messages.length()").value(1));
        mvc.perform(get(RACINE + "/" + id).with(client))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sujet").value("Demande de confirmation"));
        mvc.perform(post("/tickets/" + id + "/messages").with(agent).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Votre demande a été confirmée.\"}"))
                .andExpect(status().isCreated());
        mvc.perform(patch("/tickets/" + id + "/status").with(agent).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.messages[1].sender").value("AGENCY"));
        mvc.perform(get(RACINE + "/" + id).with(client)).andExpect(jsonPath("$.statut").value("RESOLUE"));
    }

    @Test
    void ouvreUnTicketLieAUneReservationEtLaisseLeClientRepondre() throws Exception {
        String reservation = "e6ec599a-693a-423c-b52d-5d29f5d645b5";
        when(booking.lire(eq(reservation), anyString()))
                .thenReturn(new BookingClient.BookingDetails(reservation, "client-resa"));
        var client = compte("client-resa", "CLIENT");
        var autre = compte("client-curieux", "CLIENT");
        String demande = "{\"subject\":\"Hôtel fermé\",\"content\":\"Personne à l'accueil\",\"bookingId\":\""
                + reservation + "\"}";

        String corps = mvc.perform(post("/tickets").with(client).contentType(MediaType.APPLICATION_JSON)
                        .content(demande))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.bookingId").value(reservation))
                .andExpect(jsonPath("$.messages[0].content").value("Personne à l'accueil"))
                .andReturn().getResponse().getContentAsString();
        String messages = "/tickets/" + json.readTree(corps).get("id").asLong() + "/messages";
        mvc.perform(post("/tickets").with(autre).contentType(MediaType.APPLICATION_JSON).content(demande))
                .andExpect(status().isForbidden());

        String reponse = "{\"content\":\"Avez-vous des nouvelles ?\"}";
        mvc.perform(post(messages).with(client).contentType(MediaType.APPLICATION_JSON).content(reponse))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.sender").value("CLIENT"));
        mvc.perform(post(messages).with(autre).contentType(MediaType.APPLICATION_JSON).content(reponse))
                .andExpect(status().isForbidden());

        mvc.perform(get("/tickets").with(client))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].messages.length()").value(2));
        mvc.perform(get("/tickets").with(autre)).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get("/tickets").with(compte("agent-liste", "AGENT")))
                .andExpect(jsonPath("$[?(@.userId == 'client-resa')]").isNotEmpty());
    }

    @Test
    void valideLesCorpsEtIgnoreLesIdentifiantsFournis() throws Exception {
        var client = compte("client-valide", "CLIENT");
        mvc.perform(post(RACINE).with(client).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        mvc.perform(post(RACINE).with(client).contentType(MediaType.APPLICATION_JSON)
                        .content(DEMANDE.replaceFirst("\\{", "{\"clientId\":\"intrus\",\"statut\":\"RESOLUE\",")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.clientId").value("client-valide"))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
        mvc.perform(get(RACINE).param("size", "101").with(client)).andExpect(status().isBadRequest());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void preserveLesErreursHttpDuRouteurMvc() throws Exception {
        var client = compte("client-http", "CLIENT");
        mvc.perform(patch(RACINE).with(client))
                .andExpect(status().isMethodNotAllowed()).andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status").value(405));
        mvc.perform(post(RACINE).with(client).contentType(MediaType.TEXT_PLAIN).content("Demande"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(header().exists("Accept"))
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void listeLesUrgencesEtReserveLesStatistiquesALaGestion() throws Exception {
        var client = compte("client-urgence", "CLIENT");
        var autre = compte("autre-client", "CLIENT");
        var admin = compte("admin-urgence", "ADMIN");
        long id = creer(client);
        String detail = RACINE + "/" + id;
        mvc.perform(get(RACINE).with(client))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(id));
        mvc.perform(get(RACINE + "/me").with(client))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(delete(detail).with(autre)).andExpect(status().isForbidden());
        mvc.perform(patch(detail + "/priorite").with(client).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priorite\":\"HAUTE\"}")).andExpect(status().isForbidden());
        mvc.perform(get(RACINE + "/statistiques").with(client)).andExpect(status().isForbidden());
        mvc.perform(get(RACINE + "/urgentes").with(client)).andExpect(status().isForbidden());

        mvc.perform(patch(detail + "/priorite").with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priorite\":\"HAUTE\"}")).andExpect(status().isOk());
        mvc.perform(get(RACINE + "/urgentes").with(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[?(@.id == " + id + ")]").isNotEmpty());
        mvc.perform(get(RACINE + "/statistiques").with(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.parStatut.EN_ATTENTE").isNumber());
    }

    @Test
    void verifieLaSignatureExpirationEtEmetteurDuBearer() throws Exception {
        Instant maintenant = Instant.now();
        mvc.perform(get(RACINE).header("Authorization", "Bearer jeton-invalide"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(RACINE).header("Authorization", "Bearer "
                        + signer(SignatureJwt.EMETTEUR, maintenant.minusSeconds(300), maintenant.minusSeconds(120))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(RACINE).header("Authorization", "Bearer "
                        + signer("https://autre-realm.example", maintenant, maintenant.plusSeconds(120))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(RACINE + "/me").header("Authorization", "Bearer "
                        + signer(SignatureJwt.EMETTEUR, maintenant, maintenant.plusSeconds(120))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
    }

    private String signer(String emetteur, Instant creation, Instant expiration) throws Exception {
        var claims = new JWTClaimsSet.Builder().issuer(emetteur).subject("client-signe")
                .issueTime(Date.from(creation)).expirationTime(Date.from(expiration))
                .claim("realm_access", Map.of("roles", List.of("CLIENT"))).build();
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner(cleJwt.getPrivate()));
        return jwt.serialize();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class SignatureJwt {
        static final String EMETTEUR = "https://margarita-tests.example/realms/margarita";

        @Bean
        KeyPair cleJwt() throws GeneralSecurityException {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        }

        @Bean
        JwtDecoder decodeurJwt(KeyPair keyPair) {
            var decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) keyPair.getPublic()).build();
            decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(EMETTEUR));
            return decoder;
        }
    }

    private long creer(JwtRequestPostProcessor client) throws Exception {
        String corps = mvc.perform(post(RACINE).with(client).contentType(MediaType.APPLICATION_JSON).content(DEMANDE))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(corps).get("id").asLong();
    }

    private org.springframework.test.web.servlet.ResultActions modifierStatut(
            String detail, JwtRequestPostProcessor compte, String statut) throws Exception {
        return mvc.perform(patch(detail + "/statut").with(compte).contentType(MediaType.APPLICATION_JSON)
                .content("{\"statut\":\"" + statut + "\"}"));
    }

    private JwtRequestPostProcessor compte(String sujet, String role) {
        return jwt().jwt(token -> token.subject(sujet)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
