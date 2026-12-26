import type { Dict } from './en-US';

/*
  Mexican Spanish. Weather is el clima, not el tiempo; a phone is emparejado, not vinculado;
  and a decimal point stays a point, which is one place Mexico and Spain agree and France does not.
*/

export const esMX: Dict = {
  nav: { home: 'Inicio', menu: 'Menú', audio: 'Audio', setup: 'Ajustes', map: 'Mapa' },

  languages: { 'en-US': 'English', 'fr-CA': 'Français', 'es-MX': 'Español' },

  menu: {
    destination: 'Destino',
    audio: 'Audio',
    phone: 'Teléfono',
    apps: 'Aplicaciones',
    info: 'Información',
    setup: 'Ajustes',
    display: 'Pantalla',
  },

  widgets: {
    eco: { miles: 'millas', km: 'km', latest: 'Último', range: 'Autonomía' },
    phone: {
      title: 'Scout GPS Link',
      offline: 'El teléfono no está conectado.',
      sub: 'Conecta un teléfono para usar la navegación y las funciones de teléfono en esta pantalla.',
      register: 'Registrar teléfono',
    },
    weather: { asOf: 'Hace 10 min', refresh: 'Actualizar el clima' },
    audio: {
      idle: 'Pide a Alexa que reproduzca música',
      playing: 'Reproduciendo tu mezcla',
      play: 'Reproducir',
      pause: 'Pausa',
      next: 'Siguiente',
      previous: 'Anterior',
    },
  },

  map: {
    back: 'Volver al inicio',
    zoomIn: 'Acercar',
    zoomOut: 'Alejar',
    view2dNorth: 'Mapa: 2D, norte arriba',
    view2dBearing: 'Mapa: 2D, rumbo arriba',
    view3d: 'Mapa: 3D, rumbo arriba',
    recentre: 'Centrar en el vehículo',
  },

  update: {
    modelDcu: 'ID modelo DCU',
    modelMeu: 'ID modelo MEU',
    current: 'Actual',
    next: 'Nueva',
    audio: 'Audio',
    navigation: 'Navegación',
    modelInfo: 'Info del modelo',
    history: 'Historial',
    check: 'Verificar',
    update: 'Actualizar',
    found: 'Se encontró software nuevo.',
    detail: 'Detalle de actualización',
    terms: 'Términos de servicio',
    notes: ['Sistema : estabilidad mejorada', 'Navegación : estabilidad mejorada'],
    termsBody: 'Varias correcciones de errores',
    ok: 'OK',
    agree: 'Aceptar',
    disagree: 'Rechazar',
    dialog: (size: string) => `El software nuevo pesa ${size}.`,
    dialogAsk: '¿Desea iniciar la actualización del software?',
    yes: 'Sí',
    no: 'No',
    installing: 'Instalando el software nuevo...',
    keepMedia: 'Mantenga el medio insertado y no apague el motor.',
    noUsb: 'No conecte ni desconecte dispositivos USB.',
  },

  sheet: {
    more: 'Más',
    previousPage: 'Página anterior',
    nextPage: 'Página siguiente',
    back: 'Atrás',
    dismiss: 'Cerrar',
    android: 'Pantalla del sistema Android',
    deny: 'Denegar',
    allow: 'Permitir',
  },

  audioPage: {
    source: 'Fuente',
  },

  setup: {
    categories: {
      general: 'General',
      bluetooth: 'Bluetooth',
      audio: 'Audio',
      phone: 'Teléfono',
      voice: 'Voz',
      vehicle: 'Vehículo',
      navigation: 'Navegación',
      wifi: 'Wi-Fi',
      apps: 'Aplicaciones',
    },

    pages: {
      clock: 'Reloj',
      permissions: 'Permisos',
      customize: 'Personalizar pantalla de inicio',
      pair: 'Emparejar dispositivo',
      paired: 'Dispositivos emparejados',
      contacts: 'Sincronización de contactos',
      tutorial: 'Tutorial',
      projection: 'Ajustes de proyección',
      keyboardHistory: 'Borrar historial del teclado',
      driver: 'Ajustes del conductor',
      personalData: 'Borrar datos personales',
      software: 'Actualización de software',
      gracenote: 'Actualización de la base de datos Gracenote',
      softwareInfo: 'Información de software',
      mapUpdate: 'Actualización de mapas',
      calibrate: 'Calibrar posición',
      dataPlan: 'Plan de datos',
    },

    rows: {
      clock: 'Reloj',
      language: 'Idioma',
      customize: 'Personalizar pantalla de inicio',
      projection: 'Ajustes de proyección',
      beep: 'Pitido',
      theme: 'Ajuste de tema',
      units: 'Unidad de medida',
      keyboard: 'Distribución del teclado',
      deleteKeyboardHistory: 'Borrar historial del teclado',
      memorizeKeyboardHistory: 'Memorizar historial del teclado',
      animation: 'Animación',
      driver: 'Ajustes del conductor',
      deletePersonalData: 'Borrar datos personales',
      softwareUpdate: 'Actualización de software',
      gracenoteUpdate: 'Actualización de la base de datos Gracenote',
      softwareInfo: 'Información de software',
      swSensitivity: 'Nivel de sensibilidad del software',

      bluetooth: 'Bluetooth',
      pair: 'Emparejar dispositivo',
      paired: 'Dispositivos emparejados',
      autoConnect: 'Conexión automática',
      deviceName: 'Nombre del dispositivo',
      showNotifications: 'Mostrar notificaciones',

      balance: 'Balance / Fader',
      equalizer: 'Ecualizador',
      speedVolume: 'Volumen según la velocidad',
      sourcePriority: 'Prioridad de la fuente',
      surround: 'Surround',

      autoAnswer: 'Respuesta automática',
      autoTransfer: 'Transferencia automática',
      contactSync: 'Sincronización de contactos',
      ringtoneVolume: 'Volumen del tono',
      messageNotifications: 'Notificaciones de mensajes',

      wakeWord: 'Palabra de activación',
      voiceVolume: 'Volumen de voz',
      spokenHints: 'Avisos hablados',
      tutorial: 'Tutorial',

      brightness: 'Brillo',
      autoDimmer: 'Atenuación automática',
      cameraDelay: 'Retardo de cámara',
      screenOff: 'Apagado de pantalla',

      showTraffic: 'Mostrar tráfico',
      mapDetail: 'Detalle del mapa',
      mapUpdate: 'Actualización de mapas',
      calibrate: 'Calibrar posición',

      dcm: 'DCM',
      dataPlan: 'Plan de datos',
      connection: 'Conexión',
      sendDiagnostics: 'Enviar diagnósticos',

      defaultHome: 'Aplicación de inicio predeterminada',
      location: 'Ubicación',
      installApps: 'Instalar aplicaciones',

      timeZone: 'Zona horaria',
      daylightSaving: 'Horario de verano',
      autoGps: 'Ajuste automático por GPS',
      hour24: 'Formato de 24 horas',

      widgetLayout: 'Diseño de widgets',
      showEco: 'Mostrar puntuación eco',
      showAudio: 'Mostrar información de audio',

      availableDevice: 'Dispositivo disponible',
      device: 'Dispositivo',
      phoneBook: 'Sincronización de la agenda',
      messageAccess: 'Acceso a mensajes',

      autoSync: 'Sincronización automática',
      syncFrequency: 'Frecuencia de sincronización',
      showPhotos: 'Mostrar fotos',

      topic: 'Tema',
      showHints: 'Mostrar avisos',

      updateSource: 'Origen de la actualización',
      autoUpdate: 'Actualización automática',
      autoCalibrate: 'Calibración automática',
      showCompass: 'Mostrar brújula',
      roaming: 'Itinerancia',
      automaticUpdates: 'Actualizaciones automáticas',

      /* la lista del propietario, 2026-12-25 */
      temperature: 'Unidad de temperatura',
      autoChangeScreen: 'Cambio de pantalla automático',
      softwareUpdateSetting: 'Ajustes de actualización',
      permissions: 'Permisos',

      registeredDevice: 'Dispositivo registrado',
      addNewDevice: 'Agregar dispositivo',
      removeDevice: 'Quitar dispositivo',

      common: 'Común',
      radio: 'Radio',

      connectPhone: 'Conectar teléfono',
      sounds: 'Sonidos',
      notificationsDisplay: 'Notificaciones/Pantalla',
      contactsCallHistory: 'Contactos/Historial',
      messaging: 'Mensajes',

      automaticGuidance: 'Guía automática',
      guidanceAllModes: 'Guía en todos los modos',
      recognitionPrompts: 'Avisos de reconocimiento',
      trainRecognition: 'Entrenar reconocimiento',
      recognitionTutorial: 'Tutorial de reconocimiento',
      guidanceTone: 'Tipo de tono',
      promptInterrupt: 'Interrumpir el aviso',
      resetDefault: 'Predeterminado',

      maintenance: 'Mantenimiento',
      vehicleCustomization: 'Personalización',
      valetMode: 'Modo valet',

      navHome: 'Casa',
      favorites: 'Favoritos',
      areasToAvoid: 'Zonas a evitar',
      detailedNavi: 'Ajustes detallados',

      hotspot: 'Punto de acceso Wi-Fi',
      password: 'Contraseña',
      howToConnect: 'Cómo conectar',

      dataUsageMessage: 'Mensaje de datos',
      autoDetectIphone: 'Detectar iPhone',
      usbEnhanced: 'USB en modo mejorado.',
    },

    values: {
      central: 'Central',
      eastern: 'Este',
      pacific: 'Pacífico',
      daily: 'Diario',
      weekly: 'Semanal',
      manual: 'Manual',
      basicOps: 'Operaciones básicas',
      wifi: 'Wi-Fi',
      usb: 'USB',
      clockEco: 'Reloj · Eco',
      clockScoutEco: 'Reloj · Scout · Eco',
      naviHalf: 'Navi mitad',
      phoneAudio: 'Teléfono · Audio',
      qwerty: 'QWERTY',
      qwertz: 'QWERTZ',
      abc: 'ABC',
      celsius: 'Celsius',
      fahrenheit: 'Fahrenheit',
      long: 'Largos',
      short: 'Cortos',
      tone1: 'Tono 1',
      tone2: 'Tono 2',
      tone3: 'Tono 3',
      on: 'Activado',
      off: 'Desactivado',
      high: 'Alta',
      normal: 'Normal',
      low: 'Baja',
    },

    units: {
      kmL: 'km (km/L)',
      l100: 'km (l/100 km)',
      mpgUs: 'millas (MPG EE. UU.)',
      mpgImp: 'millas (MPG imperial)',
    },

    themes: { blue: 'Azul', amber: 'Ámbar', red: 'Rojo', green: 'Verde' },

    headers: {
      installed: (v) => `Instalado: ${v}`,
      satellites: (v) => `Satélites: ${v}`,
      plan: (v) => `Plan: ${v}`,
      lastChecked: (v) => `Última comprobación: ${v}`,
    },
  },
};
