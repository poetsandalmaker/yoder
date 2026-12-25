import type { Dict } from './en-US';

/*
  Canadian French. Not French French with a different accent: a Quebec driver jumelle a phone,
  buys a forfait de données, and reads L/100 km, none of which a Paris driver would say.
*/

export const frCA: Dict = {
  nav: { home: 'Accueil', menu: 'Menu', setup: 'Réglages', map: 'Carte' },

  languages: { 'en-US': 'English', 'fr-CA': 'Français', 'es-MX': 'Español' },

  menu: {
    destination: 'Destination',
    audio: 'Audio',
    phone: 'Téléphone',
    apps: 'Applications',
    info: 'Info',
    setup: 'Réglages',
    display: 'Affichage',
  },

  widgets: {
    eco: { miles: 'miles', km: 'km', latest: 'Dernier', range: 'Autonomie' },
    phone: {
      title: 'Scout GPS Link',
      offline: 'Le téléphone n’est pas connecté.',
      sub: 'Connectez un téléphone pour utiliser la navigation et les fonctions téléphone sur cet écran.',
      register: 'Jumeler le téléphone',
    },
    weather: { asOf: 'Il y a 10 min', refresh: 'Actualiser la météo' },
    audio: {
      idle: 'Demandez à Alexa de lire de la musique',
      playing: 'Lecture de votre sélection',
      play: 'Lecture',
      pause: 'Pause',
      next: 'Suivant',
      previous: 'Précédent',
    },
  },

  map: {
    back: 'Retour à l’accueil',
    zoomIn: 'Zoom avant',
    zoomOut: 'Zoom arrière',
    view2dNorth: 'Carte : 2D, nord en haut',
    view2dBearing: 'Carte : 2D, cap en haut',
    view3d: 'Carte : 3D, cap en haut',
    recentre: 'Recentrer sur le véhicule',
  },

  update: {
    modelDcu: 'ID modèle DCU',
    modelMeu: 'ID modèle MEU',
    current: 'Actuelle',
    next: 'Nouvelle',
    audio: 'Audio',
    navigation: 'Navigation',
    modelInfo: 'Infos modèle',
    history: 'Historique',
    check: 'Vérifier',
    update: 'Mettre à jour',
    found: 'Nouveau logiciel trouvé.',
    detail: 'Détail de la mise à jour',
    terms: 'Conditions d’utilisation',
    notes: ['Système : stabilité améliorée', 'Navigation : stabilité améliorée'],
    termsBody: 'Diverses corrections de bogues',
    ok: 'OK',
    agree: 'Accepter',
    disagree: 'Refuser',
    dialog: (size: string) => `Le nouveau logiciel fait ${size}.`,
    dialogAsk: 'Voulez-vous lancer la mise à jour du logiciel?',
    yes: 'Oui',
    no: 'Non',
    installing: 'Installation du nouveau logiciel...',
    keepMedia: 'Gardez le support inséré et ne coupez pas le moteur.',
    noUsb: 'Ne branchez ni ne débranchez aucun appareil USB.',
  },

  sheet: {
    more: 'Plus',
    previousPage: 'Page précédente',
    nextPage: 'Page suivante',
    back: 'Retour',
    dismiss: 'Fermer',
    android: 'Écran système Android',
    deny: 'Refuser',
    allow: 'Autoriser',
  },

  setup: {
    categories: {
      general: 'Général',
      bluetooth: 'Bluetooth',
      audio: 'Audio',
      phone: 'Téléphone',
      voice: 'Voix',
      display: 'Affichage',
      navigation: 'Navigation',
      data: 'Données',
    },

    pages: {
      clock: 'Horloge',
      permissions: 'Autorisations',
      customize: 'Personnaliser l’écran d’accueil',
      pair: 'Jumeler un appareil',
      paired: 'Appareils jumelés',
      contacts: 'Synchronisation des contacts',
      tutorial: 'Tutoriel',
      projection: 'Réglages de projection',
      keyboardHistory: 'Supprimer l’historique du clavier',
      driver: 'Réglages du conducteur',
      personalData: 'Supprimer les données personnelles',
      software: 'Mise à jour logicielle',
      gracenote: 'Mise à jour de la base Gracenote',
      softwareInfo: 'Informations logicielles',
      mapUpdate: 'Mise à jour de la carte',
      calibrate: 'Calibrer la position',
      dataPlan: 'Forfait de données',
    },

    rows: {
      clock: 'Horloge',
      language: 'Langue',
      customize: 'Personnaliser l’écran d’accueil',
      projection: 'Réglages de projection',
      beep: 'Bip',
      theme: 'Réglage du thème',
      units: 'Unité de mesure',
      keyboard: 'Disposition du clavier',
      deleteKeyboardHistory: 'Supprimer l’historique du clavier',
      memorizeKeyboardHistory: 'Mémoriser l’historique du clavier',
      animation: 'Animation',
      driver: 'Réglages du conducteur',
      deletePersonalData: 'Supprimer les données personnelles',
      softwareUpdate: 'Mise à jour logicielle',
      gracenoteUpdate: 'Mise à jour de la base Gracenote',
      softwareInfo: 'Informations logicielles',
      swSensitivity: 'Niveau de sensibilité du logiciel',

      bluetooth: 'Bluetooth',
      pair: 'Jumeler un appareil',
      paired: 'Appareils jumelés',
      autoConnect: 'Connexion automatique',
      deviceName: 'Nom de l’appareil',
      showNotifications: 'Afficher les notifications',

      balance: 'Balance / Fader',
      equalizer: 'Égaliseur',
      speedVolume: 'Volume selon la vitesse',
      sourcePriority: 'Priorité de la source',
      surround: 'Surround',

      autoAnswer: 'Réponse automatique',
      autoTransfer: 'Transfert automatique',
      contactSync: 'Synchronisation des contacts',
      ringtoneVolume: 'Volume de la sonnerie',
      messageNotifications: 'Notifications de messages',

      wakeWord: 'Mot de réveil',
      voiceVolume: 'Volume de la voix',
      spokenHints: 'Conseils vocaux',
      tutorial: 'Tutoriel',

      brightness: 'Luminosité',
      autoDimmer: 'Gradation automatique',
      cameraDelay: 'Délai de la caméra',
      screenOff: 'Extinction de l’écran',

      showTraffic: 'Afficher le trafic',
      mapDetail: 'Détail de la carte',
      mapUpdate: 'Mise à jour de la carte',
      calibrate: 'Calibrer la position',

      dcm: 'DCM',
      dataPlan: 'Forfait de données',
      connection: 'Connexion',
      sendDiagnostics: 'Envoyer les diagnostics',

      defaultHome: 'Application d’accueil par défaut',
      location: 'Localisation',
      installApps: 'Installer des applications',

      timeZone: 'Fuseau horaire',
      daylightSaving: 'Heure d’été',
      autoGps: 'Réglage automatique par GPS',
      hour24: 'Format 24 heures',

      widgetLayout: 'Disposition des widgets',
      showEco: 'Afficher le score éco',
      showAudio: 'Afficher les infos audio',

      availableDevice: 'Appareil disponible',
      device: 'Appareil',
      phoneBook: 'Synchronisation du répertoire',
      messageAccess: 'Accès aux messages',

      autoSync: 'Synchronisation automatique',
      syncFrequency: 'Fréquence de synchronisation',
      showPhotos: 'Afficher les photos',

      topic: 'Sujet',
      showHints: 'Afficher les conseils',

      updateSource: 'Source de mise à jour',
      autoUpdate: 'Mise à jour automatique',
      autoCalibrate: 'Calibrage automatique',
      showCompass: 'Afficher la boussole',
      roaming: 'Itinérance',
      automaticUpdates: 'Mises à jour automatiques',
    },

    values: {
      central: 'Centre',
      eastern: 'Est',
      pacific: 'Pacifique',
      daily: 'Quotidien',
      weekly: 'Hebdomadaire',
      manual: 'Manuel',
      basicOps: 'Opérations de base',
      wifi: 'Wi-Fi',
      usb: 'USB',
      clockEco: 'Horloge · Éco',
      clockScoutEco: 'Horloge · Scout · Éco',
      naviHalf: 'Navi moitié',
      phoneAudio: 'Téléphone · Audio',
      qwerty: 'QWERTY',
      abc: 'ABC',
    },

    units: {
      kmL: 'km (km/L)',
      l100: 'km (L/100 km)',
      mpgUs: 'miles (MPG US)',
      mpgImp: 'miles (MPG impérial)',
    },

    themes: { blue: 'Bleu', amber: 'Ambre', red: 'Rouge', green: 'Vert' },

    headers: {
      installed: (v) => `Installé : ${v}`,
      satellites: (v) => `Satellites : ${v}`,
      plan: (v) => `Forfait : ${v}`,
      lastChecked: (v) => `Dernière vérification : ${v}`,
    },
  },
};
