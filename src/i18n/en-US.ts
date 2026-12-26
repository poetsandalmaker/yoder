/*
  English is the source. Every other language is a copy of this file with the same keys, and the
  type below makes a missing key a build error rather than a silent fallback.

  Languages are named by locale, not by language: fr-CA and es-MX, because the interface is for
  North American head units and a Quebec driver and a Paris driver do not read the same French.
  A new region is a new file, not a rewrite of an existing one.

  Rules the app inherits from here: no sentence is assembled from fragments at the call site, so
  every composed string is a function taking its values; brand and proper nouns (Gracenote, DCM,
  Alexa, Scout, QWERTY) are never translated; and the language names are always endonyms.
*/
export const enUS = {
  nav: { home: 'Home', menu: 'Menu', audio: 'Audio', setup: 'Setup', map: 'Map' },

  audio: {
    source: 'Source',
    presets: 'Presets',
    sxmReplay: 'SXM Replay',
    stationList: 'Station List',
    options: 'Options',
    sound: 'Sound',
    off: 'Audio Off',
    reorder: 'Reorder',
    radio: 'Radio',
    selectSource: 'Select Audio Source',
    holdEdit: '(Hold Edit)',
  },

  languages: { 'en-US': 'English', 'fr-CA': 'Français', 'es-MX': 'Español' },

  menu: {
    destination: 'Destination',
    audio: 'Audio',
    phone: 'Phone',
    apps: 'Apps',
    info: 'Info',
    setup: 'Setup',
    display: 'Display',
  },

  widgets: {
    eco: { miles: 'miles', km: 'km', latest: 'Latest', range: 'Range' },
    phone: {
      title: 'Scout GPS Link',
      offline: 'The phone is not connected.',
      sub: 'Connect a phone to use navigation and phone features on this screen.',
      register: 'Register phone',
    },
    weather: { asOf: 'As of 10 min. ago', refresh: 'Refresh weather' },
    audio: {
      idle: 'Ask Alexa to play music',
      playing: 'Playing your mix',
      play: 'Play',
      pause: 'Pause',
      next: 'Next',
      previous: 'Previous',
    },
  },

  map: {
    back: 'Back to home',
    zoomIn: 'Zoom in',
    zoomOut: 'Zoom out',
    view2dNorth: 'Map: 2D, north up',
    view2dBearing: 'Map: 2D, heading up',
    view3d: 'Map: 3D, heading up',
    recentre: 'Recentre on the vehicle',
  },

  update: {
    modelDcu: 'Model ID DCU',
    modelMeu: 'Model ID MEU',
    current: 'Current',
    next: 'New',
    audio: 'Audio',
    navigation: 'Navigation',
    modelInfo: 'Model Info',
    history: 'History',
    check: 'Check for Update',
    update: 'Update Software',
    found: 'New software was found.',
    detail: 'Software Update Detail',
    terms: 'Terms of Service',
    notes: ['System : Improved stability', 'Navigation : Improved stability'],
    termsBody: 'Various bug fixes',
    ok: 'OK',
    agree: 'Agree',
    disagree: 'Disagree',
    dialog: (size: string) => `The new software is ${size}.`,
    dialogAsk: 'Would you like to start the software update?',
    yes: 'Yes',
    no: 'No',
    installing: 'Installing the new software...',
    keepMedia: 'Please keep the media inserted and do not turn off the engine.',
    noUsb: 'Do not connect or disconnect USB devices.',
  },

  sheet: {
    more: 'More',
    previousPage: 'Previous page',
    nextPage: 'Next page',
    back: 'Back',
    dismiss: 'Dismiss',
    android: 'Android system screen',
    deny: 'Deny',
    allow: 'Allow',
  },

  setup: {
    categories: {
      general: 'General',
      bluetooth: 'Bluetooth',
      audio: 'Audio',
      phone: 'Phone',
      voice: 'Voice',
      vehicle: 'Vehicle',
      navigation: 'Navigation',
      wifi: 'Wi-Fi',
      apps: 'Apps',
    },

    pages: {
      clock: 'Clock',
      permissions: 'Permissions',
      customize: 'Customize Home Screen',
      pair: 'Pair New Device',
      paired: 'Paired Devices',
      contacts: 'Contact Sync',
      tutorial: 'Tutorial',
      projection: 'Projection Settings',
      keyboardHistory: 'Delete Keyboard History',
      driver: 'Driver Setting',
      personalData: 'Delete Personal Data',
      software: 'Software Update',
      gracenote: 'Gracenote Database Update',
      softwareInfo: 'Software Information',
      mapUpdate: 'Map Update',
      calibrate: 'Calibrate Position',
      dataPlan: 'Data Plan',
    },

    rows: {
      clock: 'Clock',
      language: 'Language',
      customize: 'Customize Home Screen',
      projection: 'Projection Settings',
      beep: 'Beep',
      theme: 'Theme Setting',
      units: 'Unit of Measurement',
      keyboard: 'Keyboard Layout',
      deleteKeyboardHistory: 'Delete Keyboard History',
      memorizeKeyboardHistory: 'Memorize Keyboard History',
      animation: 'Animation',
      driver: 'Driver Setting',
      deletePersonalData: 'Delete Personal Data',
      softwareUpdate: 'Software Update',
      gracenoteUpdate: 'Gracenote Database Update',
      softwareInfo: 'Software Information',
      swSensitivity: 'SW Sensitivity Level',

      bluetooth: 'Bluetooth',
      pair: 'Pair New Device',
      paired: 'Paired Devices',
      autoConnect: 'Auto Connect',
      deviceName: 'Device Name',
      showNotifications: 'Show Notifications',

      balance: 'Balance / Fader',
      equalizer: 'Equalizer',
      speedVolume: 'Speed Volume Control',
      sourcePriority: 'Source Priority',
      surround: 'Surround',

      autoAnswer: 'Auto Answer',
      autoTransfer: 'Auto Transfer',
      contactSync: 'Contact Sync',
      ringtoneVolume: 'Ringtone Volume',
      messageNotifications: 'Message Notifications',

      wakeWord: 'Wake Word',
      voiceVolume: 'Voice Volume',
      spokenHints: 'Spoken Hints',
      tutorial: 'Tutorial',

      brightness: 'Brightness',
      autoDimmer: 'Auto Dimmer',
      cameraDelay: 'Camera Delay',
      screenOff: 'Screen Off',

      showTraffic: 'Show Traffic',
      mapDetail: 'Map Detail',
      mapUpdate: 'Map Update',
      calibrate: 'Calibrate Position',

      dcm: 'DCM',
      dataPlan: 'Data Plan',
      connection: 'Connection',
      sendDiagnostics: 'Send Diagnostics',

      defaultHome: 'Default Home App',
      location: 'Location',
      installApps: 'Install Apps',

      timeZone: 'Time Zone',
      daylightSaving: 'Daylight Saving Time',
      autoGps: 'Auto Adjust by GPS',
      hour24: '24-Hour Time Format',

      widgetLayout: 'Widget Layout',
      showEco: 'Show Eco Score',
      showAudio: 'Show Audio Info',

      availableDevice: 'Available Device',
      device: 'Device',
      phoneBook: 'Phone Book Sync',
      messageAccess: 'Message Access',

      autoSync: 'Auto Sync',
      syncFrequency: 'Sync Frequency',
      showPhotos: 'Show Photos',

      topic: 'Topic',
      showHints: 'Show Hints',

      updateSource: 'Update Source',
      autoUpdate: 'Auto Update',
      autoCalibrate: 'Auto Calibrate',
      showCompass: 'Show Compass',
      roaming: 'Roaming',
      automaticUpdates: 'Automatic Updates',

      /* the owner's authoritative list, 2026-12-25 */
      temperature: 'Unit of Temperature',
      autoChangeScreen: 'Auto Change to Screen',
      softwareUpdateSetting: 'Software Update Setting',
      permissions: 'Permissions',

      registeredDevice: 'Registered Device',
      addNewDevice: 'Add New Device',
      removeDevice: 'Remove Device',

      common: 'Common',
      radio: 'Radio',

      connectPhone: 'Connect Phone',
      sounds: 'Sounds',
      notificationsDisplay: 'Notifications/Display',
      contactsCallHistory: 'Contacts/Call History',
      messaging: 'Messaging',

      automaticGuidance: 'Automatic Navigation Guidance',
      guidanceAllModes: 'Voice Guidance in All Modes',
      recognitionPrompts: 'Voice Recognition Prompts',
      trainRecognition: 'Train Voice Recognition',
      recognitionTutorial: 'Voice Recognition Tutorial',
      guidanceTone: 'Guidance Tone Type',
      promptInterrupt: 'Voice Prompt Interrupt',
      resetDefault: 'Default',

      maintenance: 'Maintenance',
      vehicleCustomization: 'Vehicle Customization',
      valetMode: 'Valet Mode',

      navHome: 'Home',
      favorites: 'Favorites',
      areasToAvoid: 'Areas to Avoid',
      detailedNavi: 'Detailed Navi. Settings',

      hotspot: 'Wi-Fi Hotspot',
      password: 'Password',
      howToConnect: 'How to Connect',

      dataUsageMessage: 'Data Usage Message',
      autoDetectIphone: 'Auto Detect iPhone App',
      usbEnhanced: 'Connect USB in enhanced mode.',
    },

    values: {
      central: 'Central',
      eastern: 'Eastern',
      pacific: 'Pacific',
      daily: 'Daily',
      weekly: 'Weekly',
      manual: 'Manual',
      basicOps: 'Basic Operations',
      wifi: 'Wi-Fi',
      usb: 'USB',
      clockEco: 'Clock · Eco',
      clockScoutEco: 'Clock · Scout · Eco',
      naviHalf: 'Navi half',
      phoneAudio: 'Phone · Audio',
      qwerty: 'QWERTY',
      qwertz: 'QWERTZ',
      abc: 'ABC',
      celsius: 'Celsius',
      fahrenheit: 'Fahrenheit',
      long: 'Long',
      short: 'Short',
      tone1: 'Tone 1',
      tone2: 'Tone 2',
      tone3: 'Tone 3',
      on: 'On',
      off: 'Off',
      high: 'High',
      normal: 'Normal',
      low: 'Low',
    },

    units: {
      kmL: 'km (km/L)',
      l100: 'km (L/100km)',
      mpgUs: 'miles (MPG US)',
      mpgImp: 'miles (MPG imperial)',
    },

    themes: { blue: 'Blue', amber: 'Amber', red: 'Red', green: 'Green' },

    headers: {
      installed: (v: string) => `Installed: ${v}`,
      satellites: (v: string) => `Satellites: ${v}`,
      plan: (v: string) => `Plan: ${v}`,
      lastChecked: (v: string) => `Last Checked: ${v}`,
    },
  },
};

export type Dict = typeof enUS;
