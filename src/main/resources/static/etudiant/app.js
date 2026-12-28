/* Espace étudiant : rendu côté client (CSR) à partir de l'API REST. */
import { api, session, ErreurApi } from './api.js';

const vue = document.getElementById('vue');
const messages = document.getElementById('messages');

const STATUTS_REUNION = { PLANIFIEE: 'Planifiée', TENUE: 'Tenue', ANNULEE: 'Annulée' };
const TYPES_OBSERVATION = { OBSERVATION: 'Observation', RECOMMANDATION: 'Recommandation' };

/* ---------- Outils de rendu ---------- */

/** Crée un élément. Les textes passent par des nœuds texte, donc jamais interprétés comme du HTML. */
function el(balise, attributs = {}, ...enfants) {
    const element = document.createElement(balise);
    for (const [nom, valeur] of Object.entries(attributs)) {
        if (valeur === null || valeur === undefined || valeur === false) continue;
        if (nom.startsWith('on')) element.addEventListener(nom.slice(2), valeur);
        else element.setAttribute(nom, valeur === true ? '' : valeur);
    }
    element.append(...enfants.flat().filter((e) => e !== null && e !== undefined));
    return element;
}

const formatDate = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'short' });
const formatDateHeure = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'short', timeStyle: 'short' });
const date = (iso) => formatDate.format(new Date(`${iso}T00:00`));
const dateHeure = (iso) => formatDateHeure.format(new Date(iso));

function annoncer(texte, type = 'success') {
    messages.replaceChildren(el('div', { class: `alert alert-${type}`, role: type === 'danger' ? 'alert' : 'status' }, texte));
}

function carte(titre, ...contenu) {
    return el('div', { class: 'card h-100' },
        el('div', { class: 'card-body' }, el('h2', { class: 'h5' }, titre), ...contenu));
}

function liste(elements, vide, rendu) {
    return elements.length === 0
        ? el('p', { class: 'text-secondary' }, vide)
        : el('ul', { class: 'list-group list-group-flush mb-3' },
            elements.map((e) => el('li', { class: 'list-group-item px-0' }, rendu(e))));
}

const detail = (texte) => el('div', { class: 'text-secondary small' }, texte);

/* ---------- Sections du stage ---------- */

function entete(s) {
    const info = (libelle, valeur) => el('div', { class: 'col' }, el('dt', {}, libelle), el('dd', {}, valeur));
    return [
        el('h1', { class: 'h2' }, s.sujet),
        el('p', {}, el('span', { class: `badge statut-${s.statut}` }, s.statutLibelle), ` ${s.entreprise}`),
        el('div', { class: 'card mb-4' }, el('div', { class: 'card-body' },
            el('dl', { class: 'row row-cols-2 row-cols-lg-4 g-3 mb-0' },
                info('Encadrant', s.encadrant ?? 'Pas encore affecté'),
                info('Période', `${date(s.dateDebut)} au ${date(s.dateFin)}`),
                info('Étapes validées', `${s.progression} %`),
                info('Avancement déclaré', `${s.avancementDeclare} %`)),
            s.description ? el('p', { class: 'mt-3 mb-0' }, s.description) : null,
            s.modifiable ? el('button', {
                type: 'button', class: 'btn btn-outline-primary btn-sm mt-3', onclick: () => afficherSaisie(s).catch(signaler),
            }, 'Modifier mon stage') : null)),
    ];
}

function etapes(s) {
    return el('div', { class: 'mb-4' }, carte('Étapes de progression',
        el('ol', { class: 'etapes' }, s.etapes.map((e) =>
            el('li', { class: e.validee ? 'validee' : null },
                el('span', {}, e.libelle),
                detail(e.validee ? `Validée le ${date(e.dateValidation)}` : 'En attente'))))));
}

function avancements(s) {
    return carte('Avancement de mes travaux',
        liste(s.avancements, 'Vous n\'avez pas encore déclaré d\'avancement.', (a) => [
            detail(`${dateHeure(a.dateDeclaration)}, ${a.pourcentage} %`), a.description,
        ]),
        s.modifiable ? formulaire('Déclarer', [
            { nom: 'description', libelle: 'Travaux réalisés', type: 'textarea', max: 2000 },
            { nom: 'pourcentage', libelle: 'Avancement global (0 à 100 %)', type: 'number' },
        ], (valeurs) => modifier(
            () => api.declarerAvancement({ ...valeurs, pourcentage: Number(valeurs.pourcentage) }),
            'Avancement déclaré')) : null);
}

function livrables(s) {
    return carte('Mes livrables',
        liste(s.livrables, 'Aucun livrable déposé.', (l) => [
            detail(dateHeure(l.dateDepot)),
            el('a', { href: l.url, target: '_blank', rel: 'noopener noreferrer' }, l.titre),
            l.commentaire ? el('div', {}, l.commentaire) : null,
            s.modifiable ? el('div', {}, el('button', {
                type: 'button', class: 'btn btn-outline-danger btn-sm mt-1', onclick: () => retirer(l),
            }, 'Supprimer')) : null,
        ]),
        s.modifiable ? formulaire('Déposer', [
            { nom: 'titre', libelle: 'Titre', type: 'text', max: 255 },
            {
                nom: 'forme', libelle: 'Forme du livrable', type: 'select', valeur: 'fichier',
                options: [{ valeur: 'fichier', texte: 'Fichier PDF ou DOCX' }, { valeur: 'lien', texte: 'Lien' }],
            },
            { nom: 'fichier', libelle: 'Fichier (10 Mo au maximum)', type: 'file', accept: '.pdf,.docx', si: { champ: 'forme', valeur: 'fichier' } },
            { nom: 'url', libelle: 'Lien (https://…)', type: 'url', max: 1000, si: { champ: 'forme', valeur: 'lien' } },
            { nom: 'commentaire', libelle: 'Commentaire (facultatif)', type: 'text', max: 1000, facultatif: true },
        ], (valeurs) => modifier(() => deposer(valeurs), 'Livrable déposé')) : null);
}

function observations(s) {
    return carte('Observations de mon encadrant',
        liste(s.observations, 'Aucune observation pour le moment.', (o) => [
            detail(`${TYPES_OBSERVATION[o.type]}, ${dateHeure(o.dateCreation)}`), o.contenu,
        ]));
}

function reunions(s) {
    return carte('Réunions de suivi',
        liste(s.reunions, 'Aucune réunion planifiée.', (r) => [
            detail(`${dateHeure(r.dateHeure)}, ${r.lieu} (${STATUTS_REUNION[r.statut]})`),
            r.ordreDuJour,
            r.compteRendu ? el('div', {}, `Compte rendu : ${r.compteRendu}`) : null,
        ]));
}

/* ---------- Formulaires et actions ---------- */

function formulaire(action, champs, envoyer) {
    const saisies = {};
    const erreurs = {};
    const groupes = champs.map((c) => {
        const id = `champ-${c.nom}`;
        const attributs = {
            id, name: c.nom, class: 'form-control', maxlength: c.max,
            required: !c.facultatif, 'aria-describedby': `${id}-erreur`,
        };
        if (c.type === 'textarea') {
            saisies[c.nom] = el('textarea', { ...attributs, rows: 3 });
        } else if (c.type === 'select') {
            saisies[c.nom] = el('select', { ...attributs, class: 'form-select' },
                el('option', { value: '' }, 'Choisir dans la liste'),
                c.options.map((o) => el('option', { value: o.valeur }, o.texte)));
        } else {
            saisies[c.nom] = el('input', { ...attributs, type: c.type, accept: c.accept, ...(c.type === 'number' ? { min: 0, max: 100, step: 1 } : {}) });
        }
        if (c.valeur !== undefined && c.valeur !== null) saisies[c.nom].value = c.valeur;
        erreurs[c.nom] = el('div', { class: 'invalid-feedback', id: `${id}-erreur` });
        return el('div', { class: 'mb-3' },
            el('label', { class: 'form-label', for: id }, c.libelle), saisies[c.nom], erreurs[c.nom]);
    });

    // Un champ avec « si » n'apparaît que lorsque la liste concernée a la valeur attendue
    const actualiser = () => champs.forEach((c, i) => {
        if (!c.si) return;
        const visible = saisies[c.si.champ].value === c.si.valeur;
        groupes[i].hidden = !visible;
        saisies[c.nom].disabled = !visible;
    });
    actualiser();
    const bouton = el('button', { type: 'submit', class: 'btn btn-primary' }, action);

    return el('form', {
        onchange: actualiser,
        async onsubmit(evenement) {
            evenement.preventDefault();
            Object.values(saisies).forEach((s) => s.classList.remove('is-invalid'));
            bouton.disabled = true;
            try {
                await envoyer(Object.fromEntries(new FormData(evenement.target)));
            } catch (erreur) {
                signaler(erreur);
                for (const [champ, message] of Object.entries(erreur.champs ?? {})) {
                    if (!saisies[champ]) continue;
                    saisies[champ].classList.add('is-invalid');
                    erreurs[champ].textContent = message;
                }
            } finally {
                bouton.disabled = false;
            }
        },
    }, groupes, bouton);
}

const AUTRE = { champ: 'entrepriseId', valeur: 'autre' };

/** Formulaire du stage : vide pour une création, rempli avec le stage actuel pour une modification. */
async function formulaireStage(s = null) {
    const entreprises = await api.entreprises();
    return el('div', {},
        formulaire(s ? 'Enregistrer' : 'Créer mon stage', [
            { nom: 'sujet', libelle: 'Sujet', type: 'text', max: 255, valeur: s?.sujet },
            {
                nom: 'entrepriseId', libelle: 'Entreprise d\'accueil', type: 'select', valeur: s?.entrepriseId,
                options: [
                    ...entreprises.map((e) => ({ valeur: e.id, texte: e.ville ? `${e.nom} (${e.ville})` : e.nom })),
                    { valeur: 'autre', texte: 'Mon entreprise n\'est pas dans la liste' },
                ],
            },
            { nom: 'entreprise.nom', libelle: 'Nom de l\'entreprise', type: 'text', max: 255, si: AUTRE },
            { nom: 'entreprise.ville', libelle: 'Ville (facultatif)', type: 'text', max: 255, facultatif: true, si: AUTRE },
            { nom: 'entreprise.secteur', libelle: 'Secteur d\'activité (facultatif)', type: 'text', max: 255, facultatif: true, si: AUTRE },
            { nom: 'dateDebut', libelle: 'Date de début', type: 'date', valeur: s?.dateDebut },
            { nom: 'dateFin', libelle: 'Date de fin', type: 'date', valeur: s?.dateFin },
            { nom: 'description', libelle: 'Description (facultatif)', type: 'textarea', max: 2000, facultatif: true, valeur: s?.description },
        ], (valeurs) => modifier(
            () => (s ? api.modifierStage(valeurs) : api.creerStage(valeurs)),
            s ? 'Stage modifié' : 'Stage enregistré')));
}

async function afficherSaisie(s = null) {
    const contenu = await formulaireStage(s);
    messages.replaceChildren();
    vue.replaceChildren(el('div', { class: 'etroit' },
        el('h1', { class: 'h2' }, s ? 'Modifier mon stage' : 'Saisir mon stage'),
        contenu,
        s ? el('button', { type: 'button', class: 'btn btn-outline-secondary mt-2', onclick: () => afficherStage().catch(signaler) }, 'Annuler')
            : el('a', { class: 'btn btn-outline-secondary mt-2', href: '#accueil' }, 'Retour au tableau de bord')));
}

/** Envoie une modification, puis recharge le stage : le serveur reste la source des valeurs calculées. */
async function modifier(action, succes) {
    await action();
    await afficherStage();
    annoncer(succes);
}

/** Envoie d'abord le fichier, puis enregistre le livrable avec l'adresse reçue. */
async function deposer({ forme, fichier, ...livrable }) {
    if (forme === 'fichier') {
        if (fichier.size > 10 * 1024 * 1024) throw new ErreurApi(400, 'Le fichier dépasse 10 Mo.');
        livrable.url = (await api.envoyerFichier(fichier)).url;
    }
    return api.deposerLivrable(livrable);
}

async function retirer(livrable) {
    if (!window.confirm(`Supprimer le livrable « ${livrable.titre} » ?`)) return;
    await modifier(() => api.supprimerLivrable(livrable.id), 'Livrable supprimé').catch(signaler);
}

function signaler(erreur) {
    if (!(erreur instanceof ErreurApi)) console.error(erreur);
    if (erreur.statut === 401 && session.lire()) afficherConnexion();
    annoncer(erreur instanceof ErreurApi ? erreur.message : 'Une erreur inattendue est survenue.', 'danger');
}

/* ---------- Écrans ---------- */

function afficherConnexion() {
    session.fermer();
    document.getElementById('session').hidden = true;
    const form = formulaire('Se connecter', [
        { nom: 'email', libelle: 'E-mail', type: 'email' },
        { nom: 'motDePasse', libelle: 'Mot de passe', type: 'password' },
    ], async (identifiants) => {
        const donnees = await api.connecter(identifiants);
        if (donnees.role !== 'ETUDIANT') {
            throw new ErreurApi(403, 'Cet espace est réservé aux étudiants.');
        }
        session.ouvrir(donnees);
        messages.replaceChildren();
        await demarrer();
    });
    const submitBtn = form.querySelector('button[type="submit"]');
    if (submitBtn) submitBtn.classList.add('w-100');

    vue.replaceChildren(el('div', { class: 'connexion' },
        el('div', { class: 'card' },
            el('div', { class: 'card-body p-4' },
                el('h1', { class: 'h3' }, 'Espace étudiant'),
                el('p', { class: 'text-secondary' }, 'Connectez-vous pour suivre votre stage.'),
                form,
                el('div', { class: 'mt-3' },
                    el('a', { class: 'lien-pill', href: '/connexion' }, '👨‍💼 Accès administration et enseignants'))))));
}

async function afficherStage() {
    const s = await api.monStage();
    const colonne = (contenu) => el('div', { class: 'col' }, contenu);
    vue.replaceChildren(...entete(s), etapes(s),
        el('div', { class: 'row row-cols-1 row-cols-lg-2 g-4' },
            colonne(avancements(s)), colonne(livrables(s)), colonne(observations(s)), colonne(reunions(s))));
}
let messageSansStage = '';
/** Renvoie le stage de l'étudiant, ou null s'il n'en a pas (le serveur en donne la raison). */
async function stageOuNull() {
    try {
        return await api.monStage();
    } catch (erreur) {
        if (erreur.statut === 404) { messageSansStage = `${erreur.message}.`; return null; }
        throw erreur;
    }
}

function carteAccent(titre, accent, ...contenu) {
    return el('div', { class: `card card-accent-${accent} h-100` },
        el('div', { class: 'card-body p-4' }, el('h2', { class: 'h5' }, titre), ...contenu));
}

function carteEncadrant(p) {
    return carteAccent('Mon encadrant', 'gold', ...(p.encadrant
        ? [
            el('div', { class: 'nom-avec-avatar mb-2' },
                el('span', { class: 'avatar-etu' }, '👨‍🏫'),
                el('span', { class: 'fs-5 fw-bold' }, p.encadrant)),
            p.encadrantDepartement ? el('p', { class: 'text-secondary mb-2' }, p.encadrantDepartement) : null,
            el('a', { class: 'btn btn-outline-primary btn-sm', href: `mailto:${p.encadrantEmail}` }, `✉️ ${p.encadrantEmail}`),
        ]
        : [el('p', { class: 'text-secondary mb-0' }, 'Aucun encadrant ne vous est encore affecté. L\'administration s\'en charge.')]));
}

function carteStage(s) {
    if (!s) {
        return carteAccent('Mon stage', 'blue',
            el('p', { class: 'text-secondary' }, messageSansStage),
            el('a', { class: 'btn btn-primary', href: '#stage' }, 'Saisir mon stage'));
    }
    const prochaine = s.etapes.find((e) => !e.validee);
    return carteAccent('Mon stage', 'blue',
        el('p', { class: 'fs-5 fw-bold mb-1' }, s.sujet),
        el('p', {}, el('span', { class: `badge statut-${s.statut}` }, s.statutLibelle), `  🏢 ${s.entreprise}`),
        el('div', { class: 'progress mb-2', role: 'progressbar', 'aria-label': 'Étapes validées', 'aria-valuenow': s.progression, 'aria-valuemin': 0, 'aria-valuemax': 100 },
            el('div', { class: 'progress-bar', style: `width: ${s.progression}%` }, `${s.progression} %`)),
        prochaine ? el('p', { class: 'text-secondary small' }, `Prochaine étape : ${prochaine.libelle}`) : null,
        el('a', { class: 'btn btn-primary btn-sm mt-1', href: '#stage' }, 'Ouvrir mon stage →'));
}

function carteReunion(s) {
    const prochaine = s.reunions
        .filter((r) => r.statut === 'PLANIFIEE' && new Date(r.dateHeure) >= new Date())
        .sort((a, b) => new Date(a.dateHeure) - new Date(b.dateHeure))[0];
    return carteAccent('Prochaine réunion', 'green', ...(prochaine
        ? [detail(`${dateHeure(prochaine.dateHeure)}, ${prochaine.lieu}`), el('p', { class: 'mt-2 mb-0 fw-medium' }, prochaine.ordreDuJour)]
        : [el('p', { class: 'text-secondary mb-0' }, 'Aucune réunion à venir.')]));
}

function carteObservation(s) {
    const derniere = s.observations[0];
    return carteAccent('Dernière observation', 'purple', ...(derniere
        ? [detail(`${TYPES_OBSERVATION[derniere.type]}, ${dateHeure(derniere.dateCreation)}`), el('p', { class: 'mt-2 mb-0' }, derniere.contenu)]
        : [el('p', { class: 'text-secondary mb-0' }, 'Aucune observation pour le moment.')]));
}

async function afficherAccueil() {
    const [profil, s] = await Promise.all([api.monProfil(), stageOuNull()]);
    const nbValidees = s ? s.etapes.filter((e) => e.validee).length : 0;
    const totalEtapes = s ? s.etapes.length : 0;
    const kpiTile = (label, valeur, couleur, emoji) =>
        el('div', { class: `kpi-tile kpi-${couleur}` },
            el('div', { class: 'kpi-label' }, label),
            el('div', { class: 'kpi-num' }, valeur),
            el('span', { class: 'kpi-emoji' }, emoji));

    const kpis = s ? el('div', { class: 'kpi-grid' },
        kpiTile('Progression', `${s.progression} %`, 'blue', '📈'),
        kpiTile('Étapes validées', `${nbValidees}/${totalEtapes}`, 'green', '✅'),
        kpiTile('Avancement déclaré', `${s.avancementDeclare} %`, 'gold', '⚡'),
        kpiTile('Livrables', `${s.livrables.length}`, 'purple', '📁')) : null;

    const cartes = [carteStage(s), carteEncadrant(profil), ...(s ? [carteReunion(s), carteObservation(s)] : [])];
    vue.replaceChildren(
        el('div', { class: 'hero-iit d-flex flex-wrap justify-content-between align-items-center gap-3' },
            el('div', { class: 'd-flex align-items-center gap-3' },
                el('span', { class: 'avatar-etu', style: 'width:52px;height:52px;font-size:1.6rem;' }, '🎓'),
                el('div', {},
                    el('h1', { class: 'h2' }, `Bienvenue, ${profil.nomComplet}`),
                    el('p', {}, [profil.matricule, profil.filiere, profil.niveau].filter(Boolean).join(' · ')))),
            el('a', { class: 'btn btn-light fw-bold text-primary', href: '#stage' }, s ? 'Voir mon stage' : 'Saisir mon stage')),
        ...(kpis ? [kpis] : []),
        el('div', { class: 'row row-cols-1 row-cols-lg-2 g-4' }, cartes.map((c) => el('div', { class: 'col' }, c))));
}

async function ouvrirStage() {
    const s = await stageOuNull();
    await (s ? afficherStage() : afficherSaisie());
}

/** Affiche la page indiquée par l'adresse : #accueil (par défaut) ou #stage. */
async function naviguer() {
    if (!session.lire()) return;
    const page = window.location.hash === '#stage' ? '#stage' : '#accueil';
    document.querySelectorAll('.lien-menu').forEach((lien) => lien.classList.toggle('actif', lien.getAttribute('href') === page));
    messages.replaceChildren();
    try {
        await (page === '#stage' ? ouvrirStage() : afficherAccueil());
    } catch (erreur) {
        vue.replaceChildren();
        signaler(erreur);
    }
}

async function demarrer() {
    const utilisateur = session.lire();
    if (!utilisateur) {
        afficherConnexion();
        return;
    }
    document.getElementById('utilisateur').textContent = utilisateur.nomComplet;
    document.getElementById('session').hidden = false;
    await naviguer();
}

window.addEventListener('hashchange', naviguer);
document.getElementById('deconnexion').addEventListener('click', () => {
    messages.replaceChildren();
    window.history.replaceState(null, '', window.location.pathname);
    afficherConnexion();
});
demarrer();