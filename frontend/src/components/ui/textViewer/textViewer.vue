<style scoped>
  .card {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 10px 20px rgba(0, 0, 0, 0.2);
    padding: 32px;
    overflow: hidden;
    border-radius: 10px;
    background: transparent;
    border: 2px solid #dfd8d8;
    transition: all 0.5s cubic-bezier(0.23, 1, 0.320, 1);
    margin-bottom: 100px;
  }

  .content {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 20px;
    color: #131313;
    width: 100%;
    transition: all 0.5s cubic-bezier(0.23, 1, 0.320, 1);
  }

  .content .heading {
    font-weight: 700;
    font-size: 32px;
    text-align: center;
    width: 100%;
    font-family:  'Montserrat', 'PingFang SC', 'Hiragino Sans GB', sans-serif;
  }

  .content .para {
    font-weight: 400;
    font-size: 32px;
    line-height: 1.5;
    text-align: center;
    width: 100%;
    white-space: pre-line;
    font-family:  'Open Sans', '仿宋', sans-serif;
  }

  .card:hover {
    box-shadow: 0 0 20px rgba(9, 117, 241, 0.8);
    border-color: #0974f1;
  }
</style>

<template>
  <div class="card">
    <div class="content">
      <p class="heading">{{ title }}
      </p><p class="para">
        {{ body }}
      </p>
    </div>
  </div>
</template>


<script lang="ts">
import { defineComponent, type PropType } from 'vue'

export default defineComponent({
  name: 'NotificationComponent',

  props: {
    // 通知标题，必填
    title: {
      type: String as PropType<string>,
      required: true
    },

    // 通知内容，必填
    body: {
      type: String as PropType<string>,
      required: true
    },
  },

})
</script>
