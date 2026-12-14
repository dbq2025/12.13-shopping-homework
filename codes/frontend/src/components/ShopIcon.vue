<script setup lang="ts">
defineProps<{name:string}>()
const paths: Record<string,string> = {
  search:'M18 10.5a7.5 7.5 0 1 1-15 0 7.5 7.5 0 1 1 15 0M16 16l5 5',
  user:'M16 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0M4 21a8 7 0 0 1 16 0',
  heart:'M12 21 3.8 13C-2 6.5 6.2.1 12 6.7 17.8.1 26 6.5 20.2 13Z',
  cart:'M2 3h3l3 13h11l2-9H6M10 20a1 1 0 1 1-2 0 1 1 0 1 1 2 0M19 20a1 1 0 1 1-2 0 1 1 0 1 1 2 0',
  耳机:'M3 15v-3a9 9 0 1 1 18 0v3M3 14a2 2 0 0 1 2-2h2v9H5a2 2 0 0 1-2-2ZM21 14a2 2 0 0 0-2-2h-2v9h2a2 2 0 0 0 2-2Z',
  键盘:'M2 5h20v14H2ZM6 9h.1M10 9h.1M14 9h.1M18 9h.1M6 12h.1M10 12h.1M14 12h.1M18 12h.1M8 15h8',
  鼠标:'M5 9a7 7 0 0 1 14 0v6a7 7 0 0 1-14 0ZM12 6v4',
  显示器:'M2 4h20v13H2ZM12 17v4M8 21h8',
  next:'m9 5 7 7-7 7',
  book:'M12 6Q7 3 2 5v14q5-2 10 1 5-3 10-1V5q-5-2-10 1v14',
  grid:'M3 3h7v7H3ZM14 3h7v7h-7ZM3 14h7v7H3ZM14 14h7v7h-7Z',
}
</script>
<template>
  <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor"
    stroke-width="1.8" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true">
    <path :d="Object.hasOwn(paths,name) ? paths[name] : paths.grid"/>
  </svg>
</template>
