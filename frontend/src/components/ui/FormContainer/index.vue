<style scoped>
  .form-box {
    max-width: 100%;
    background: #f1f7fe;
    overflow: hidden;
    border-radius: 16px;
    color: #010101;
  }

  .form {
    position: relative;
    display: flex;
    flex-direction: column;
    padding: 32px 24px 24px;
    gap: 16px;
    text-align: center;
  }

  /*Form text*/
  .title {
    font-weight: bold;
    font-size: 1.6rem;
  }

  .subtitle {
    font-size: 1rem;
    color: #666;
  }

  /*Inputs box*/
  .form-container {
    overflow: hidden;
    border-radius: 8px;
    background-color: #fff;
    margin: 1rem 0 .5rem;
    width: 100%;
  }

  .input1 {
    background: none;
    border: 0;
    outline: 0;
    height: 40px;
    width: 100%;
    border-bottom: 1px solid #eee;
    font-size: .9rem;
    padding: 8px 15px;
  }
  .input2 {
    background: none;
    border: 0;
    outline: 0;
    height: 40px;
    width: 100%;
    border-bottom: 1px solid #eee;
    font-size: .9rem;
    padding: 8px 15px;

    resize: vertical; /* 允许垂直调整高度 */
    min-height: 80px; /* 设置最小高度 */
    border-bottom: 1px solid #eee; /* 保留底部边框 */
    box-sizing: border-box; /* 确保内边距不影响尺寸 */
  }

  /*Button*/
  .form button {
    width: 15%;
    background-color: #0066ff;
    color: #fff;
    border: 0;
    border-radius: 24px;
    padding: 5px 2px;
    font-size: 1rem;
    font-weight: 600;
    cursor: pointer;
    transition: background-color .3s ease;
  }

  .form button:hover {
    background-color: #005ce6;
  }
</style>

<template>
  <div class="form-box">
    <form class="form">
      <span class="title">Get In Touch</span>
      <span class="subtitle">来信注明来意, 我会尽快回复。</span>
      <div class="form-container">
        <input type="Name" class="input1" placeholder="* Name">
        <input type="email" class="input1" placeholder="* E-mail">
        <input type="Phone" class="input1" placeholder="Phone">
        <textarea type="Message" class="input2" placeholder="* Message" rows="4" />
      </div>
      <button class="mx-auto" type="button" disabled title="M5 接上留言接口后启用">Send</button>
    </form>
  </div>
</template>
