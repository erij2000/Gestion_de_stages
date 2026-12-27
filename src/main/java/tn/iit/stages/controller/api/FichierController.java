package tn.iit.stages.controller.api;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import tn.iit.stages.service.FichierService;

/** Dépôt et téléchargement des livrables au format PDF ou DOCX. */
@RestController
public class FichierController {

    private static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private final FichierService fichiers;

    @Autowired
    public FichierController(FichierService fichiers) {
        this.fichiers = fichiers;
    }

    /** Renvoie l'adresse du fichier, que le client enregistre ensuite dans le livrable. */
    @PostMapping("/api/mon-stage/fichiers")
    public Map<String, String> deposer(@RequestParam(name = "fichier") MultipartFile fichier) {
        return Map.of("url", "/fichiers/" + fichiers.enregistrer(fichier));
    }

    @GetMapping("/fichiers/{nom}")
    public ResponseEntity<Resource> telecharger(@PathVariable("nom") String nom) {
        Resource contenu = new FileSystemResource(fichiers.trouver(nom));
        MediaType type = nom.endsWith(".pdf") ? MediaType.APPLICATION_PDF : MediaType.parseMediaType(DOCX);
        return ResponseEntity.ok().contentType(type).body(contenu);
    }
}
