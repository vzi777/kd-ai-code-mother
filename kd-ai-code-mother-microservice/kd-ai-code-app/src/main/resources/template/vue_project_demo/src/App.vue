<template>
  <div class="app-container">
    <!-- 全局导航栏 -->
    <Navbar/>
    <!-- 路由视图 -->
    <main class="main-content">
      <router-view/>
    </main>
    <!-- 全局页脚 -->
    <Footer/>
  </div>
</template>

<script setup>
import Navbar from './components/Navbar.vue'
import Footer from './components/Footer.vue'
</script>

<style scoped>
.app-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.main-content {
  flex: 1;
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
  box-sizing: border-box;
}

/* 响应式适配 */
@media (max-width: 768px) {
  .main-content {
    padding: 15px;
  }
}

@media (max-width: 480px) {
  .main-content {
    padding: 10px;
  }
}
</style>