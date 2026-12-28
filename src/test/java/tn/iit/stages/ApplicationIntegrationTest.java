package tn.iit.stages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.StageRepository;

/** Parcourt l'application complète sur H2, avec les données de démonstration. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class ApplicationIntegrationTest {

    private static final String STAGE = "{\"sujet\":\"Application mobile\",\"dateDebut\":\"2027-02-01\",\"dateFin\":\"2027-06-01\"}";

    @Autowired private MockMvc mvc;
    @Autowired private StageRepository stages;
    @Autowired private EtudiantRepository etudiants;

    /** Les tests ne passent pas par main : les données sont donc insérées ici. */
    @BeforeAll
    static void insererDonnees(@Autowired ApplicationContext contexte) {
        GestionStagesApplication.insererDonnees(contexte);
    }

    private static RequestPostProcessor admin() {
        return user("admin@iit.tn").roles("ADMIN");
    }

    private static RequestPostProcessor enseignant() {
        return user("enseignant@iit.tn").roles("ENSEIGNANT");
    }

    private Long stageDeDemo() {
        return stages.trouverParEmailEtudiant("etudiant@iit.tn").orElseThrow().getId();
    }

    /** Se connecte à l'API et renvoie la valeur de l'en-tête Authorization. */
    private String jeton(String email) throws Exception {
        String reponse = mvc.perform(post("/api/connexion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"motDePasse\":\"demo1234\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(reponse, "$.jeton");
    }

    // ----- Pages Thymeleaf -----

    @Test
    void laPageDeConnexionEstPublique() throws Exception {
        mvc.perform(get("/connexion")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Se connecter")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/admin", "/admin/stages", "/admin/etudiants",
            "/admin/etudiants/nouveau", "/admin/enseignants", "/admin/enseignants/nouveau",
            "/admin/entreprises", "/admin/entreprises/nouveau"})
    void lesPagesAdministrateurSAffichent(String url) throws Exception {
        mvc.perform(get(url).with(admin())).andExpect(status().isOk());
    }

    @Test
    void lesPagesDUnStageSAffichent() throws Exception {
        Long id = stageDeDemo();
        mvc.perform(get("/admin/stages/" + id).with(admin())).andExpect(status().isOk());
        mvc.perform(get("/encadrant").with(enseignant())).andExpect(status().isOk());
        mvc.perform(get("/encadrant/stages/" + id).with(enseignant())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Planifier")));
    }

    @Test
    void laRechercheEtLaPaginationFiltrentLesEtudiants() throws Exception {
        mvc.perform(get("/admin/etudiants").param("motCle", "trabelsi").with(admin()))
                .andExpect(content().string(containsString("Yosra")))
                .andExpect(content().string(not(containsString("Skander"))));
        assertThat(etudiants.chercher("", false, org.springframework.data.domain.PageRequest.of(1, 5))
                .getContent()).hasSize(1);
        assertThat(etudiants.chercher("", true, org.springframework.data.domain.PageRequest.of(0, 5))
                .getTotalElements()).isEqualTo(3);
    }

    @Test
    void unFormulaireInvalideReafficheLesErreurs() throws Exception {
        mvc.perform(post("/admin/etudiants").with(admin()).with(csrf()).param("nom", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Le nom est obligatoire")));
    }

    @Test
    void lAdministrateurCreeUnEtudiant() throws Exception {
        mvc.perform(post("/admin/etudiants").with(admin()).with(csrf())
                        .param("matricule", "T-1").param("nom", "Test").param("prenom", "Test")
                        .param("email", "test@iit.tn").param("motDePasse", "motdepasse"))
                .andExpect(redirectedUrl("/admin/etudiants"));
        assertThat(etudiants.existsByMatriculeIgnoreCase("t-1")).isTrue();
    }

    // ----- Sécurité -----

    @Test
    void sansConnexionLAccesEstRefuse() throws Exception {
        mvc.perform(get("/admin")).andExpect(redirectedUrlPattern("**/connexion"));
        mvc.perform(get("/api/mon-stage")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/mon-stage").header("Authorization", "Bearer faux.jeton.recu"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unMauvaisMotDePasseEstRefuse() throws Exception {
        mvc.perform(post("/api/connexion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"etudiant@iit.tn\",\"motDePasse\":\"incorrect\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void chaqueRoleResteDansSonEspace() throws Exception {
        mvc.perform(get("/admin").with(enseignant())).andExpect(status().isForbidden());
        mvc.perform(get("/api/stages").header("Authorization", jeton("etudiant@iit.tn")))
                .andExpect(status().isForbidden());
    }

    @Test
    void unEnseignantNeVoitPasLeStageDUnCollegue() throws Exception {
        mvc.perform(get("/encadrant/stages/" + stageDeDemo())
                        .with(user("h.masmoudi@iit.tn").roles("ENSEIGNANT")))
                .andExpect(status().isForbidden());
    }

    // ----- API REST -----

    @Test
    void lEtudiantConsulteSonStage() throws Exception {
        mvc.perform(get("/api/mon-stage").header("Authorization", jeton("etudiant@iit.tn")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etudiant").value("Amine Ben Salah"))
                .andExpect(jsonPath("$.etapes.length()").value(5))
                .andExpect(jsonPath("$.progression").value(20))
                .andExpect(content().string(not(containsString("motDePasse"))));
    }

    @Test
    void unEtudiantSansStageSaisitLeSien() throws Exception {
        String jeton = jeton("r.hammami@iit.tn");
        mvc.perform(get("/api/mon-stage").header("Authorization", jeton)).andExpect(status().isNotFound());
        String reponse = mvc.perform(get("/api/entreprises").header("Authorization", jeton))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Integer entrepriseId = JsonPath.read(reponse, "$[0].id");

        mvc.perform(post("/api/mon-stage").param("entrepriseId", entrepriseId.toString())
                        .header("Authorization", jeton).contentType(MediaType.APPLICATION_JSON).content(STAGE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.etudiant").value("Rayen Hammami"))
                .andExpect(jsonPath("$.etapes.length()").value(5))
                .andExpect(jsonPath("$.statut").value("PLANIFIE"));
        mvc.perform(put("/api/mon-stage").param("entrepriseId", entrepriseId.toString())
                        .header("Authorization", jeton).contentType(MediaType.APPLICATION_JSON)
                        .content(STAGE.replace("Application mobile", "Site web")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sujet").value("Site web"));
    }

    @Test
    void unEtudiantAjouteUneEntrepriseAbsenteDeLaListe() throws Exception {
        String avecEntreprise = STAGE.replace("}", ",\"entreprise\":{\"nom\":\"Nouvelle SARL\",\"ville\":\"Gabès\"}}");
        mvc.perform(post("/api/mon-stage").header("Authorization", jeton("i.gharbi@iit.tn"))
                        .contentType(MediaType.APPLICATION_JSON).content(avecEntreprise))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.entreprise").value("Nouvelle SARL"));
        mvc.perform(get("/admin/entreprises").param("motCle", "nouvelle").with(admin()))
                .andExpect(content().string(containsString("Nouvelle SARL")));
    }

    @Test
    void lEtudiantVoitSonEncadrantMemeSansStage() throws Exception {
        mvc.perform(get("/api/mon-profil").header("Authorization", jeton("etudiant@iit.tn")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.encadrant").value("Sonia Karray"))
                .andExpect(jsonPath("$.encadrantEmail").value("enseignant@iit.tn"));
        mvc.perform(get("/api/mon-profil").header("Authorization", jeton("r.hammami@iit.tn")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.encadrant").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void unEtudiantNePeutPasSaisirDeuxStages() throws Exception {
        mvc.perform(post("/api/mon-stage").param("entrepriseId", "1")
                        .header("Authorization", jeton("etudiant@iit.tn"))
                        .contentType(MediaType.APPLICATION_JSON).content(STAGE))
                .andExpect(status().isConflict());
    }

    @Test
    void unStageAnnuleEstRemplaceParLeNouveau() throws Exception {
        String jeton = jeton("etudiant@iit.tn");
        mvc.perform(post("/admin/stages/" + stageDeDemo() + "/annuler").with(admin()).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/api/mon-stage").header("Authorization", jeton)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(containsString("annulé")));

        mvc.perform(post("/api/mon-stage").param("entrepriseId", "1").header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON).content(STAGE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sujet").value("Application mobile"))
                .andExpect(jsonPath("$.statut").value("PLANIFIE"));
        assertThat(stages.count()).isEqualTo(3);
    }

    @Test
    void unStageSansSujetEstRefuse() throws Exception {
        mvc.perform(post("/api/mon-stage").param("entrepriseId", "1")
                        .header("Authorization", jeton("r.hammami@iit.tn"))
                        .contentType(MediaType.APPLICATION_JSON).content(STAGE.replace("Application mobile", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champs.sujet").exists());
    }

    @Test
    void lEtudiantDeclareUnAvancement() throws Exception {
        mvc.perform(post("/api/mon-stage/avancements").header("Authorization", jeton("etudiant@iit.tn"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Écrans terminés\",\"pourcentage\":50}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pourcentage").value(50));
    }

    @Test
    void lEtudiantDeposeUnFichierPdf() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile("fichier", "Rapport.pdf", "application/pdf", "%PDF-1.4".getBytes());
        String reponse = mvc.perform(multipart("/api/mon-stage/fichiers").file(pdf)
                        .header("Authorization", jeton("etudiant@iit.tn")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String url = JsonPath.read(reponse, "$.url");
        try {
            mvc.perform(get(url)).andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                    .andExpect(content().bytes("%PDF-1.4".getBytes()));
            mvc.perform(post("/api/mon-stage/livrables").header("Authorization", jeton("etudiant@iit.tn"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titre\":\"Rapport\",\"url\":\"" + url + "\"}"))
                    .andExpect(status().isCreated());
        } finally {
            Files.deleteIfExists(Path.of("uploads", url.substring("/fichiers/".length())));
        }
    }

    @Test
    void unFichierDUnAutreTypeEstRefuse() throws Exception {
        MockMultipartFile programme = new MockMultipartFile("fichier", "virus.exe", "application/pdf", new byte[] {1});
        mvc.perform(multipart("/api/mon-stage/fichiers").file(programme)
                        .header("Authorization", jeton("etudiant@iit.tn")))
                .andExpect(status().isConflict());
        mvc.perform(get("/fichiers/application.properties")).andExpect(status().isNotFound());
    }

    @Test
    void unLienDangereuxEstRefuse() throws Exception {
        mvc.perform(post("/api/mon-stage/livrables").header("Authorization", jeton("etudiant@iit.tn"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Test\",\"url\":\"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champs.url").exists());
    }

    @Test
    void lApiExposeLesStatistiques() throws Exception {
        mvc.perform(get("/api/statistiques").header("Authorization", jeton("admin@iit.tn")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nbStages").value(3))
                .andExpect(jsonPath("$.etudiantsSansEncadrant").value(3));
    }
}
