/* =====================================================================
   OliveConnect — Tableau de bord (énoncé : « Suivre et évaluer les
   performances : indicateurs clés (rendements, délais, taux de
   remplissage des bennes) »). Partagé : Responsable de collecte et
   Administrateur. Paquetage « performances » de la conception.
   Les valeurs viennent du serveur : GET /api/indicateurs.
   Graphiques : Chart.js 4.6.3 (une seule série par graphique,
   chaque graphique a son tableau de données pour l'accessibilité).
   ===================================================================== */

let graphiques = [];      // instances Chart.js à détruire avant de redessiner

/*
 * Étape 5 : les indicateurs sont CALCULÉS PAR LE SERVEUR (GET /api/indicateurs,
 * classe GestionnaireIndicateurs du paquetage « performances »). L'écran ne fait que les dessiner.
 */

/** Un graphique en barres, une seule série, couleur olive. */
function graphiqueBarres(idCanvas, libelles, valeurs, unite, horizontal = false, entiers = false) {
  if (typeof Chart === "undefined") return;
  Chart.defaults.font.family = "Inter, system-ui, sans-serif";
  Chart.defaults.color = "#5F6368";
  graphiques.push(new Chart(document.getElementById(idCanvas), {
    type: "bar",
    data: { labels: libelles, datasets: [{ data: valeurs, backgroundColor: "#556B2F", hoverBackgroundColor: "#3F5122", borderRadius: 4, maxBarThickness: 40 }] },
    options: {
      indexAxis: horizontal ? "y" : "x",
      responsive: true,
      maintainAspectRatio: false,
      plugins: {
        legend: { display: false },              // une seule série : pas de légende
        tooltip: { callbacks: { label: c => `${Number(c.raw).toLocaleString("fr-FR")} ${unite}` } }
      },
      scales: {
        // L'axe des valeurs : grille discrète ; « entiers » pour des comptages (pas de 1,5 récolte)
        x: { grid: { display: horizontal, color: "#EFEADB" }, border: { display: false }, ticks: horizontal && entiers ? { precision: 0 } : {} },
        y: { grid: { display: !horizontal, color: "#EFEADB" }, border: { display: false }, beginAtZero: true, ticks: !horizontal && entiers ? { precision: 0 } : {} }
      }
    }
  }));
}

/** Tableau de données repliable sous un graphique. */
function tableauDonnees(titre, entetes, lignes) {
  return `<details style="margin-top:.75rem"><summary>Voir les données</summary>
    <table class="tableau" style="font-size:.88rem;margin-top:.5rem"><caption class="visuellement-cache">${titre}</caption>
      <thead><tr>${entetes.map(e => `<th>${e}</th>`).join("")}</tr></thead>
      <tbody>${lignes.map(l => `<tr>${l.map(c => `<td>${c}</td>`).join("")}</tr>`).join("")}</tbody></table></details>`;
}

Espace.enregistrer("indicateurs", {
  titre: "Tableau de bord",
  aide: `<ul><li><strong>Rendement</strong> : kilos d'olives récoltés par hectare.</li>
         <li><strong>Délai</strong> : nombre de jours entre la déclaration de la récolte et la tournée.</li>
         <li><strong>Taux de remplissage</strong> : poids reçu au pressoir divisé par la capacité de la benne.</li>
         <li><strong>Réalisation</strong> : quantité récoltée divisée par la quantité estimée.</li></ul>
         <p>Survolez une barre pour voir sa valeur ; « Voir les données » affiche le tableau.</p>`,
  async afficher(conteneur) {
    graphiques.forEach(g => g.destroy());
    graphiques = [];
    const ind = await Api.lire("/api/indicateurs");
    const ou = (valeur, texte) => (valeur === null ? "—" : texte);
    conteneur.innerHTML = `
      <div class="tuiles">
        <div class="tuile"><div class="valeur">${kg(ind.totalRecolteKg)}</div><div class="libelle">Olives récoltées</div></div>
        <div class="tuile"><div class="valeur">${ou(ind.rendementMoyenKgHa, `${ind.rendementMoyenKgHa?.toLocaleString("fr-FR")} kg/ha`)}</div><div class="libelle">Rendement moyen</div></div>
        <div class="tuile"><div class="valeur">${ou(ind.delaiMoyenJours, `${ind.delaiMoyenJours?.toFixed(1).replace(".", ",")} j`)}</div><div class="libelle">Délai moyen déclaration → collecte</div></div>
        <div class="tuile"><div class="valeur">${ou(ind.remplissageMoyen, `${Math.round(ind.remplissageMoyen)} %`)}</div><div class="libelle">Remplissage moyen des bennes</div></div>
      </div>
      <p class="aide-champ" style="margin:.75rem 0 1.25rem">Réalisation des récoltes terminées : ${ou(ind.realisation, `${ind.realisation} % de la quantité estimée`)}</p>
      <div class="grille-2">
        <section class="carte-ui">
          <h2 style="font-size:1.05rem">Rendement par verger (kg/ha)</h2>
          <div style="height:260px"><canvas id="g-rendement" role="img" aria-label="Rendement par verger en kilos par hectare"></canvas></div>
          ${tableauDonnees("Rendement par verger", ["Verger", "Récolté", "Surface", "Rendement"],
            ind.rendements.map(x => [echapper(x.verger), kg(x.recolteKg), `${x.surfaceHa} ha`, `${x.kgHa.toLocaleString("fr-FR")} kg/ha`]))}
        </section>
        <section class="carte-ui">
          <h2 style="font-size:1.05rem">Quantité récoltée par zone (kg)</h2>
          <div style="height:260px"><canvas id="g-zones" role="img" aria-label="Quantité récoltée par zone en kilos"></canvas></div>
          ${tableauDonnees("Quantité par zone", ["Zone", "Quantité"], ind.zones.map(z => [echapper(z.zone), kg(z.kg)]))}
        </section>
        <section class="carte-ui">
          <h2 style="font-size:1.05rem">Récoltes par statut</h2>
          <div style="height:260px"><canvas id="g-statuts" role="img" aria-label="Nombre de récoltes par statut"></canvas></div>
          ${tableauDonnees("Récoltes par statut", ["Statut", "Nombre"], ind.parStatut.map(s => [STATUT_RECOLTE[s.statut]?.libelle ?? s.statut, s.nombre]))}
        </section>
        <section class="carte-ui">
          <h2 style="font-size:1.05rem">Remplissage des bennes à la réception</h2>
          ${ind.remplissages.length ? `<div class="tableau-conteneur" style="box-shadow:none"><table class="tableau" style="font-size:.9rem">
            <thead><tr><th>Benne</th><th>Date</th><th>Poids reçu</th><th>Taux</th></tr></thead>
            <tbody>${ind.remplissages.map(x => `<tr><td>${echapper(x.benne)}</td><td>${formaterDate(x.date)}</td><td>${kg(x.poids)} / ${kg(x.capacite)}</td>
              <td style="min-width:120px">${x.taux} %<div class="progression"><div style="width:${Math.min(100, x.taux)}%"></div></div></td></tr>`).join("")}</tbody>
          </table></div>` : blocVide("scale", "Aucune réception enregistrée.")}
        </section>
      </div>`;

    graphiqueBarres("g-rendement", ind.rendements.map(x => x.verger.replace("Verger ", "")), ind.rendements.map(x => x.kgHa), "kg/ha", true);
    graphiqueBarres("g-zones", ind.zones.map(z => z.zone), ind.zones.map(z => z.kg), "kg");
    graphiqueBarres("g-statuts", ind.parStatut.map(s => STATUT_RECOLTE[s.statut]?.libelle ?? s.statut), ind.parStatut.map(s => s.nombre), "récolte(s)", true, true);
  }
});
