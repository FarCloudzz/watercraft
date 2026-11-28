<!-- src/components/GlobalDock.vue -->
<template>
  <div>
    <Dock class="mb-6">
      <DockIcon v-for="icon in icons" :key="icon"  class="relative z-10 hover:z-20 motion-safe:animate-float" @click="Login">
        <img :src="`/icons/${icon}.svg`" class="dock-icon size-full ">
      </DockIcon>
    </Dock>
  </div>
</template>

<script setup lang="ts">
// import Dock from "@/components/Dock/Dock.vue"
// import DockIcon from "@/components/Dock/DockIcon.vue"
// import DockSeparator from "@/components/Dock/DockSeparator.vue"

import Dock from "./Dock.vue"
import DockIcon from "./DockIcon.vue"
import { useRouter } from 'vue-router'

const router = useRouter()

const icons = ['whatsapp', 'carrd', 'steam', 'Bash_light', 'hugging_face', 'GitHub_light'] as const

function Login() {
  router.push({name: 'login'})
}

</script>

<style>


</style>