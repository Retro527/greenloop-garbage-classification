<script setup>
defineProps({
  name: { type: String, default: 'dot' },
  size: { type: [Number, String], default: 20 },
  strokeWidth: { type: [Number, String], default: 1.8 }
})

const icons = {
  home: ['M3 10.7 12 3l9 7.7V21a1 1 0 0 1-1 1h-5.5v-7h-5v7H4a1 1 0 0 1-1-1z'],
  search: ['M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14Z', 'm20 20-4.2-4.2'],
  calendar: ['M5 5h14a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1Z', 'M8 3v4M16 3v4M4 10h16'],
  gift: ['M4 9h16v11H4z', 'M2 5h20v4H2z', 'M12 5v15', 'M12 5c-2.5 0-4-1-4-2.5S9.5 0 12 5c2.5-5 6-2.5 6-1S14.5 5 12 5Z'],
  message: ['M4 5h16a1 1 0 0 1 1 1v11a1 1 0 0 1-1 1H9l-5 4v-4H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1Z', 'M8 10h8M8 14h5'],
  user: ['M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z', 'M4 21a8 8 0 0 1 16 0'],
  leaf: ['M20 4C12 4 5 8 5 15c0 3 2 5 5 5 7 0 10-8 10-16Z', 'M4 21c2-7 6-10 12-12'],
  recycle: ['M7 7l5-4 5 4', 'M17 7l3 5-3 5', 'M20 17l-3 5H7', 'M4 12 7 7', 'M12 16l-3-3 3-3', 'M9 13h7'],
  list: ['M8 6h13M8 12h13M8 18h13', 'M3 6h.01M3 12h.01M3 18h.01'],
  chart: ['M4 20V10M10 20V4M16 20v-7M22 20H2'],
  dashboard: ['M4 4h7v7H4zM13 4h7v4h-7zM13 12h7v8h-7zM4 15h7v5H4z'],
  settings: ['M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z', 'M19 12a7 7 0 0 0-.1-1l2-1.5-2-3.4-2.3 1a7 7 0 0 0-1.7-1L14.5 3h-5L9 6a7 7 0 0 0-1.7 1L5 6.1 3 9.5 5 11a7 7 0 0 0 0 2l-2 1.5 2 3.4 2.3-1a7 7 0 0 0 1.7 1l.5 3h5l.5-3a7 7 0 0 0 1.7-1l2.3 1 2-3.4-2-1.5c.1-.3.1-.7.1-1Z'],
  logout: ['M10 4H5a1 1 0 0 0-1 1v14a1 1 0 0 0 1 1h5', 'M14 8l4 4-4 4M18 12H9'],
  plus: ['M12 5v14M5 12h14'],
  edit: ['M4 20h4L20 8l-4-4L4 16v4Z', 'M13.5 5.5l4 4'],
  trash: ['M4 7h16M9 7V4h6v3M6 7l1 14h10l1-14', 'M10 11v6M14 11v6'],
  check: ['M4 12l5 5L20 6'],
  x: ['M6 6l12 12M18 6 6 18'],
  truck: ['M2 6h11v11H2z', 'M13 10h4l3 3v4h-7z', 'M6 20a2 2 0 1 0 0-4 2 2 0 0 0 0 4ZM17 20a2 2 0 1 0 0-4 2 2 0 0 0 0 4Z'],
  clock: ['M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18Z', 'M12 7v5l3 2'],
  phone: ['M6 3h4l2 5-3 2a13 13 0 0 0 5 5l2-3 5 2v4a2 2 0 0 1-2 2A17 17 0 0 1 4 5a2 2 0 0 1 2-2Z'],
  pin: ['M12 21s7-6 7-11a7 7 0 1 0-14 0c0 5 7 11 7 11Z', 'M12 12a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5Z'],
  arrow: ['M5 12h14M14 6l6 6-6 6'],
  bell: ['M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9', 'M10 21h4'],
  box: ['M3 7l9-4 9 4v10l-9 4-9-4z', 'M3 7l9 4 9-4M12 11v10'],
  users: ['M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z', 'M2 21a7 7 0 0 1 14 0', 'M17 4a3.5 3.5 0 0 1 0 7M18 14a6 6 0 0 1 4 6'],
  bag: ['M5 8h14l-1 13H6L5 8Z', 'M9 8V6a3 3 0 0 1 6 0v2'],
  clipboard: ['M7 4h10a1 1 0 0 1 1 1v16H6V5a1 1 0 0 1 1-1Z', 'M9 4V2h6v2M9 9h6M9 13h6M9 17h4'],
  spark: ['M12 2l2.2 6.8L21 11l-6.8 2.2L12 20l-2.2-6.8L3 11l6.8-2.2z'],
  refresh: ['M20 11a8 8 0 1 0-2.3 6.7', 'M20 4v7h-7'],
  dot: ['M12 12h.01']
}
</script>

<template>
  <svg :width="size" :height="size" viewBox="0 0 24 24" fill="none"
       :stroke-width="strokeWidth" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round"
       aria-hidden="true">
    <path v-for="(d, i) in (icons[name] || icons.dot)" :key="i" :d="d" />
  </svg>
</template>
