/* Accès HTTP à l'API REST : jeton JWT, JSON et erreurs. */

export class ErreurApi extends Error {
    constructor(statut, message, champs = {}) {
        super(message);
        this.statut = statut;
        this.champs = champs;
    }
}

/* Le jeton est gardé dans sessionStorage : il disparaît à la fermeture de l'onglet. */
export const session = {
    lire: () => JSON.parse(sessionStorage.getItem('session') ?? 'null'),
    ouvrir: (donnees) => sessionStorage.setItem('session', JSON.stringify(donnees)),
    fermer: () => sessionStorage.removeItem('session'),
};

async function requete(methode, url, corps) {
    const options = { method: methode, headers: { Accept: 'application/json' } };
    const jeton = session.lire()?.jeton;
    if (jeton) {
        options.headers.Authorization = `Bearer ${jeton}`;
    }
    if (corps instanceof FormData) {
        options.body = corps;
    } else if (corps !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(corps);
    }

    let reponse;
    try {
        reponse = await fetch(url, options);
    } catch {
        throw new ErreurApi(0, 'Le serveur est injoignable. Vérifiez votre connexion.');
    }

    if (!reponse.ok) {
        const probleme = await reponse.json().catch(() => ({}));
        const parDefaut = reponse.status === 401 ? 'Votre session a expiré. Reconnectez-vous.' : 'La demande a échoué.';
        throw new ErreurApi(reponse.status, probleme.detail ?? parDefaut, probleme.champs);
    }
    return reponse.status === 204 ? null : reponse.json();
}

/** L'entreprise vient de la liste (identifiant) ou est décrite par l'étudiant (valeur « autre »). */
function envoyerStage(methode, { entrepriseId, 'entreprise.nom': nom, 'entreprise.ville': ville, 'entreprise.secteur': secteur, ...stage }) {
    return entrepriseId === 'autre'
        ? requete(methode, '/api/mon-stage', { ...stage, entreprise: { nom, ville, secteur } })
        : requete(methode, `/api/mon-stage?entrepriseId=${entrepriseId}`, stage);
}

export const api = {
    connecter: (identifiants) => requete('POST', '/api/connexion', identifiants),
    monProfil: () => requete('GET', '/api/mon-profil'),
    monStage: () => requete('GET', '/api/mon-stage'),
    entreprises: () => requete('GET', '/api/entreprises'),
    creerStage: (stage) => envoyerStage('POST', stage),
    modifierStage: (stage) => envoyerStage('PUT', stage),
    declarerAvancement: (avancement) => requete('POST', '/api/mon-stage/avancements', avancement),
    deposerLivrable: (livrable) => requete('POST', '/api/mon-stage/livrables', livrable),
    envoyerFichier: (fichier) => {
        const formulaire = new FormData();
        formulaire.append('fichier', fichier);
        return requete('POST', '/api/mon-stage/fichiers', formulaire);
    },
    supprimerLivrable: (id) => requete('DELETE', `/api/mon-stage/livrables/${id}`),
};
