/* =====================================================================
   OliveConnect — Carte interactive des vergers (Leaflet)
   Cas d'utilisation « Consulter les informations publiques » (fiche 2.4.2) :
   - étape 4 : afficher les vergers (maturité, type d'olives, statut de récolte)
   - étape 5 : filtres zone / variété / maturité, sélection d'un verger
   - A1 : recherche d'une zone → la carte se centre sur elle
   - E1 : service cartographique indisponible → liste sous forme de tableau
   - E2 : aucun résultat → message « Aucun résultat »
   ===================================================================== */

const CENTRE_SFAX = [34.78, 10.48];

/** Crée une carte Leaflet avec le fond OpenStreetMap (et la vue satellite si demandée). */
function creerFondDeCarte(idConteneur, { interactive = true, zoom = 9, satellite = false } = {}) {
  const carte = L.map(idConteneur, {
    scrollWheelZoom: false,          // la molette fait défiler la page, pas zoomer la carte
    dragging: interactive,
    zoomControl: interactive
  }).setView(CENTRE_SFAX, zoom);

  const plan = L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
  }).addTo(carte);

  if (satellite) {
    const vueSatellite = L.tileLayer(
      "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}", {
        maxZoom: 19,
        attribution: "Imagerie &copy; Esri, Maxar, Earthstar Geographics"
      });
    // Sélecteur « Plan / Satellite » en haut à droite de la carte
    L.control.layers({ "Plan": plan, "Satellite": vueSatellite }, null, { collapsed: false }).addTo(carte);
  }
  return carte;
}

/** Épingle colorée selon le niveau de maturité du verger. */
function iconeVerger(niveauMaturite) {
  return L.divIcon({
    className: "",
    html: `<div class="marqueur-verger" style="background:${NIVEAU_MAT[niveauMaturite].couleur}"></div>`,
    iconSize: [26, 26],
    iconAnchor: [13, 30],
    popupAnchor: [0, -28]
  });
}

/** Contenu de la fenêtre d'information d'un verger (informations publiques uniquement). */
function contenuFenetre(v) {
  const mat = NIVEAU_MAT[v.niveauMaturite];
  const statut = STATUT_VERGER[v.statut];
  return `<h4>${echapper(v.nom)}</h4>
          <div>Zone : ${echapper(v.localisation)}</div>
          <div>Variété : <strong>${echapper(v.variete)}</strong></div>
          <div>Maturité : <span class="badge badge-${v.niveauMaturite}">${mat.libelle}</span></div>
          <div>Récolte : <span class="badge ${statut.badge}">${statut.libelle}</span></div>`;
}

/** Ajoute la légende des couleurs de maturité en bas à droite. */
function ajouterLegende(carte) {
  const legende = L.control({ position: "bottomright" });
  legende.onAdd = () => {
    const div = L.DomUtil.create("div", "legende-carte");
    div.innerHTML = "<strong>Maturité</strong>" + Object.values(NIVEAU_MAT)
      .map(m => `<div><span style="background:${m.couleur}"></span>${m.libelle}</div>`).join("");
    return div;
  };
  legende.addTo(carte);
}

/** Construit le tableau des vergers (vue liste, et solution de secours si la carte ne charge pas). */
function afficherListe(conteneur, vergers) {
  if (vergers.length === 0) {
    conteneur.innerHTML = `<p class="message-vide">Aucun résultat.</p>`;
    return;
  }
  const lignes = vergers.map(v => `
    <tr>
      <td>${echapper(v.nom)}</td>
      <td>${echapper(v.localisation)}</td>
      <td>${echapper(v.variete)}</td>
      <td><span class="badge badge-${v.niveauMaturite}">${NIVEAU_MAT[v.niveauMaturite].libelle}</span></td>
      <td><span class="badge ${STATUT_VERGER[v.statut].badge}">${STATUT_VERGER[v.statut].libelle}</span></td>
    </tr>`).join("");
  conteneur.innerHTML = `
    <table class="liste-vergers">
      <caption class="visuellement-cache">Liste des vergers</caption>
      <thead><tr><th>Verger</th><th>Zone</th><th>Variété</th><th>Maturité</th><th>Récolte</th></tr></thead>
      <tbody>${lignes}</tbody>
    </table>`;
}

/** Remplit une liste déroulante (<select>) avec des options. */
function remplirSelect(select, options) {
  options.forEach(({ valeur, libelle }) => select.add(new Option(libelle, valeur)));
}

/** Distance en kilomètres entre deux points GPS (formule de haversine). */
function distanceKm(lat1, lng1, lat2, lng2) {
  const rad = d => d * Math.PI / 180;
  const a = Math.sin(rad(lat2 - lat1) / 2) ** 2 +
            Math.cos(rad(lat1)) * Math.cos(rad(lat2)) * Math.sin(rad(lng2 - lng1) / 2) ** 2;
  return 6371 * 2 * Math.asin(Math.sqrt(a));     // 6371 km = rayon de la Terre
}

/**
 * Petite carte pour CHOISIR une position (formulaires verger et alerte).
 * - un clic sur la carte place l'épingle ;
 * - le bouton « Utiliser ma position » demande la géolocalisation au navigateur ;
 * - la position choisie est recopiée dans les champs latitude / longitude.
 * Renvoie un objet { placer(lat, lng), localiser() }.
 */
function brancherSelecteurPosition(idCarte, champLat, champLng, boutonGps) {
  const carte = creerFondDeCarte(idCarte, { zoom: 9, satellite: true });
  let epingle = null;

  function placer(lat, lng, centrer = true) {
    lat = Number(lat.toFixed(5));
    lng = Number(lng.toFixed(5));
    if (epingle) epingle.setLatLng([lat, lng]);
    else epingle = L.marker([lat, lng], { draggable: true }).addTo(carte)
      .on("dragend", e => placer(e.target.getLatLng().lat, e.target.getLatLng().lng, false));
    champLat.value = lat;
    champLng.value = lng;
    champLat.dispatchEvent(new Event("blur"));        // relance la validation du champ
    if (centrer) carte.setView([lat, lng], Math.max(carte.getZoom(), 13));
  }

  /** Géolocalisation ; en cas de refus : choix manuel sur la carte (scénario alternatif A1). */
  function localiser() {
    if (!navigator.geolocation) {
      afficherToast("Géolocalisation indisponible", "Touchez la carte pour indiquer la position.", "erreur");
      return;
    }
    boutonGps.disabled = true;
    navigator.geolocation.getCurrentPosition(
      pos => { boutonGps.disabled = false; placer(pos.coords.latitude, pos.coords.longitude); },
      () => {
        boutonGps.disabled = false;
        afficherToast("Position non obtenue", "Géolocalisation refusée ou indisponible : touchez la carte pour indiquer la position.", "erreur");
      },
      { enableHighAccuracy: true, timeout: 10000 });
  }

  carte.on("click", e => placer(e.latlng.lat, e.latlng.lng, false));
  boutonGps?.addEventListener("click", localiser);
  // Dans une fenêtre qui vient de s'ouvrir, Leaflet doit recalculer la taille de la carte
  setTimeout(() => carte.invalidateSize(), 150);
  return { placer, localiser, carte };
}

/* ---------------------------------------------------------------------
   Initialisation de la page d'accueil (seulement si la page contient la carte publique)
   --------------------------------------------------------------------- */
document.addEventListener("DOMContentLoaded", async () => {
  if (!document.getElementById("carte-vergers")) return;   // carte.js est aussi utilisé dans les espaces
  let vergers;
  try {
    vergers = await Api.lire("/api/vergers");               // adresse publique : pas besoin d'être connecté
  } catch (e) {
    document.getElementById("compteur-resultats").textContent = e.message;
    afficherToast("Vergers indisponibles", e.message, "erreur");
    return;
  }
  document.getElementById("nb-vergers").textContent = vergers.length;

  const zoneListe = document.getElementById("liste-vergers");
  const zoneCarte = document.getElementById("carte-vergers");
  const boutonVue = document.getElementById("bouton-vue");
  const champZone = document.getElementById("filtre-zone");
  const selectVariete = document.getElementById("filtre-variete");
  const selectMaturite = document.getElementById("filtre-maturite");
  const compteur = document.getElementById("compteur-resultats");

  // Options des filtres : variétés présentes dans les données + valeurs de NiveauMat
  const varietes = [...new Set(vergers.map(v => v.variete))].sort();
  remplirSelect(selectVariete, varietes.map(v => ({ valeur: v, libelle: v })));
  remplirSelect(selectMaturite, Object.entries(NIVEAU_MAT).map(([cle, m]) => ({ valeur: cle, libelle: m.libelle })));

  // E1 : si la bibliothèque Leaflet n'a pas pu être chargée, on affiche la liste à la place
  if (typeof L === "undefined") {
    zoneCarte.hidden = true;
    zoneListe.hidden = false;
    boutonVue.hidden = true;
    document.getElementById("carte-apercu").innerHTML = `<p class="message-vide">Carte indisponible.</p>`;
    afficherListe(zoneListe, vergers);
    afficherToast("Carte indisponible", "Les vergers sont affichés sous forme de liste.", "erreur");
    return;
  }

  // Petite carte d'aperçu (non interactive)
  const apercu = creerFondDeCarte("carte-apercu", { interactive: false, zoom: 8 });
  vergers.forEach(v => L.marker([v.latitude, v.longitude], { icon: iconeVerger(v.niveauMaturite) }).addTo(apercu));

  // Grande carte : un groupe de marqueurs que l'on vide et remplit à chaque filtrage
  const carte = creerFondDeCarte("carte-vergers", { satellite: true });
  ajouterLegende(carte);
  const groupeMarqueurs = L.featureGroup().addTo(carte);

  function appliquerFiltres() {
    const zone = champZone.value.trim().toLowerCase();
    const resultat = vergers.filter(v =>
      (!zone || v.localisation.toLowerCase().includes(zone) || v.nom.toLowerCase().includes(zone)) &&
      (!selectVariete.value || v.variete === selectVariete.value) &&
      (!selectMaturite.value || v.niveauMaturite === selectMaturite.value));

    groupeMarqueurs.clearLayers();
    resultat.forEach(v =>
      L.marker([v.latitude, v.longitude], { icon: iconeVerger(v.niveauMaturite), title: v.nom, alt: v.nom })
        .bindPopup(contenuFenetre(v))
        .addTo(groupeMarqueurs));

    compteur.textContent = resultat.length === 0 ? "Aucun résultat."     // E2
                         : `${resultat.length} verger(s) affiché(s).`;
    afficherListe(zoneListe, resultat);

    // A1 : quand on cherche une zone, la carte se centre sur les vergers trouvés
    if (zone && resultat.length > 0) {
      carte.fitBounds(groupeMarqueurs.getBounds(), { padding: [40, 40], maxZoom: 12 });
    }
  }

  // Les filtres réagissent pendant la saisie (« input ») et au changement de liste (« change »)
  champZone.addEventListener("input", appliquerFiltres);
  selectVariete.addEventListener("change", appliquerFiltres);
  selectMaturite.addEventListener("change", appliquerFiltres);
  document.getElementById("form-filtres").addEventListener("submit", e => e.preventDefault());

  // Bascule carte ⇄ liste
  boutonVue.addEventListener("click", () => {
    const versListe = zoneListe.hidden;
    zoneListe.hidden = !versListe;
    zoneCarte.hidden = versListe;
    boutonVue.querySelector("span").textContent = versListe ? "Afficher la carte" : "Afficher en liste";
    if (!versListe) carte.invalidateSize();   // Leaflet doit recalculer sa taille quand la carte réapparaît
  });

  appliquerFiltres();
});
