package tn.iit.stages.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;

/** Enregistre et retrouve les livrables PDF et DOCX dans le dossier uploads. */
@Service
public class FichierService {

    private static final Path DOSSIER = Path.of("uploads").toAbsolutePath();

    /** Enregistre le fichier sous un nom aléatoire et renvoie ce nom. */
    public String enregistrer(MultipartFile fichier) {
        String nom = String.valueOf(fichier.getOriginalFilename()).toLowerCase();
        if (fichier.isEmpty() || !(nom.endsWith(".pdf") || nom.endsWith(".docx"))) {
            throw new RegleMetierException("Choisissez un fichier PDF ou DOCX");
        }
        String nomStocke = UUID.randomUUID() + (nom.endsWith(".pdf") ? ".pdf" : ".docx");
        try (InputStream contenu = fichier.getInputStream()) {
            Files.createDirectories(DOSSIER);
            Files.copy(contenu, DOSSIER.resolve(nomStocke));
        } catch (IOException e) {
            throw new UncheckedIOException("Le fichier n'a pas pu être enregistré", e);
        }
        return nomStocke;
    }

    /** Seuls les noms créés par enregistrer sont acceptés : impossible de sortir du dossier. */
    public Path trouver(String nom) {
        if (!nom.matches("[0-9a-f-]{36}\\.(pdf|docx)") || !Files.exists(DOSSIER.resolve(nom))) {
            throw new RessourceIntrouvableException("Fichier introuvable");
        }
        return DOSSIER.resolve(nom);
    }
}
