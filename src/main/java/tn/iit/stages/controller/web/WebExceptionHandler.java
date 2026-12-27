package tn.iit.stages.controller.web;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import tn.iit.stages.exception.RessourceIntrouvableException;

/** Pages d'erreur des écrans SSR. Les refus métier sont affichés par les contrôleurs eux-mêmes. */
@ControllerAdvice(basePackages = "tn.iit.stages.controller.web")
public class WebExceptionHandler {

    @ExceptionHandler(RessourceIntrouvableException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String introuvable(RessourceIntrouvableException e, Model model) {
        model.addAttribute("message", e.getMessage());
        return "erreur";
    }
}
