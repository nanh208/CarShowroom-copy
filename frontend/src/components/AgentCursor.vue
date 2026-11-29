<template>
  <Teleport to="body">
    <!-- Highlight Rectangle Framing the Target Element -->
    <div
      v-if="agentWalk.active && agentWalk.highlightRect"
      class="ac-focus-ring"
      :class="{ selecting: agentWalk.selecting }"
      :style="{
        top: `${agentWalk.highlightRect.top}px`,
        left: `${agentWalk.highlightRect.left}px`,
        width: `${agentWalk.highlightRect.width}px`,
        height: `${agentWalk.highlightRect.height}px`
      }"
      aria-hidden="true"
    />

    <!-- Global Animated Virtual Agent Cursor -->
    <div
      v-if="agentWalk.active && agentWalk.visible"
      class="ac-cursor-layer"
      :class="{ clicking: agentWalk.clicking, selecting: agentWalk.selecting, done: agentWalk.completed }"
      :style="{ transform: `translate3d(${agentWalk.x}px, ${agentWalk.y}px, 0)` }"
      aria-hidden="true"
    >
      <span v-if="agentWalk.clicking" class="ac-ripple" />
      <svg class="ac-pointer" viewBox="0 0 28 28" width="28" height="28">
        <path
          d="M4 3L12.2 23.5L15.6 15.8L23.5 12.6L4 3Z"
          fill="#800b1b"
          stroke="#ffffff"
          stroke-width="2"
          stroke-linejoin="round"
        />
      </svg>
      <div
        v-if="agentWalk.badge"
        class="ac-cursor-pill"
        :class="{
          flipLeft: agentWalk.x > winW - 250,
          flipTop: agentWalk.y > winH - 130
        }"
      >
        <i class="ac-pill-dot" />
        <span>{{ agentWalk.badge }}</span>
      </div>
    </div>

    <!-- Floating Live Automation HUD -->
    <transition name="ac-hud-fade">
      <div v-if="agentWalk.active" class="ac-hud" role="status" aria-live="polite">
        <div class="ac-hud-left">
          <span :class="['ac-hud-ico', { ok: agentWalk.completed }]">{{ agentWalk.completed ? '✓' : 'AI' }}</span>
          <div class="ac-hud-txt">
            <small>THEO DÕI AGENT THAO TÁC · {{ agentWalk.stepIndex }}/{{ agentWalk.stepTotal }}</small>
            <b>{{ agentWalk.stepTitle }}</b>
          </div>
        </div>
        <div class="ac-hud-actions">
          <button type="button" class="ac-hud-btn" @click="reopenChat">Mở lại Chat</button>
          <button type="button" class="ac-hud-btn ac-hud-stop" @click="stopAgentWalkthrough(false)">
            {{ agentWalk.completed ? 'Đóng' : 'Dừng' }}
          </button>
        </div>
      </div>
    </transition>
  </Teleport>
</template>

<script setup>
import { computed } from 'vue'
import { agentWalk, stopAgentWalkthrough, assistantState } from '../stores/assistant'

const winW = computed(() => (typeof window !== 'undefined' ? window.innerWidth : 1440))
const winH = computed(() => (typeof window !== 'undefined' ? window.innerHeight : 900))

function reopenChat() {
  stopAgentWalkthrough(false)
  assistantState.chatOpen = true
}
</script>

<style scoped>
.ac-focus-ring {
  position: fixed;
  z-index: 9998;
  border: 2px solid #b91c1c;
  border-radius: 6px;
  pointer-events: none;
  box-shadow: 0 0 0 4px rgba(185, 28, 28, 0.16);
  transition: top 0.28s cubic-bezier(0.22, 1, 0.36, 1), left 0.28s cubic-bezier(0.22, 1, 0.36, 1), width 0.28s ease, height 0.28s ease;
}
.ac-focus-ring.selecting {
  border-color: #2563eb;
  background: rgba(37, 99, 235, 0.16);
  box-shadow: 0 0 0 4px rgba(37, 99, 235, 0.18);
}

.ac-cursor-layer {
  position: fixed;
  top: 0;
  left: 0;
  z-index: 9999;
  pointer-events: none;
  transition: transform 0.42s cubic-bezier(0.22, 1, 0.36, 1);
  will-change: transform;
}
.ac-pointer {
  display: block;
  filter: drop-shadow(0 4px 10px rgba(0, 0, 0, 0.45));
  transform: translate(-3px, -3px);
  transition: transform 0.14s ease;
}
.ac-cursor-layer.clicking .ac-pointer {
  transform: translate(-3px, -3px) scale(0.84);
}
.ac-ripple {
  position: absolute;
  top: -14px;
  left: -14px;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 2.5px solid #e11d48;
  animation: ac-click-wave 0.38s ease-out forwards;
}
@keyframes ac-click-wave {
  from { transform: scale(0.35); opacity: 1; }
  to { transform: scale(1.75); opacity: 0; }
}

.ac-cursor-pill {
  position: absolute;
  left: 22px;
  top: 16px;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 6px 12px;
  border-radius: 999px;
  background: #11131a;
  color: #ffffff;
  border: 1px solid rgba(255, 255, 255, 0.22);
  box-shadow: 0 10px 26px rgba(0, 0, 0, 0.4);
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}
.ac-cursor-pill.flipLeft {
  left: auto;
  right: 16px;
}
.ac-cursor-pill.flipTop {
  top: -38px;
}
.ac-pill-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #f59e0b;
  flex-shrink: 0;
}
.ac-cursor-layer.selecting .ac-pill-dot { background: #38bdf8; }
.ac-cursor-layer.done .ac-pill-dot { background: #22c55e; }

.ac-hud {
  position: fixed;
  left: 50%;
  bottom: 20px;
  transform: translateX(-50%);
  z-index: 10000;
  width: min(640px, calc(100vw - 24px));
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 10px 14px;
  border-radius: 12px;
  background: #11131a;
  color: #ffffff;
  border: 1px solid rgba(255, 255, 255, 0.18);
  box-shadow: 0 20px 44px rgba(0, 0, 0, 0.45);
  font-family: 'Be Vietnam Pro', sans-serif;
}
.ac-hud-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.ac-hud-ico {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: #800b1b;
  color: #ffffff;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 800;
  flex-shrink: 0;
}
.ac-hud-ico.ok { background: #15803d; }
.ac-hud-txt {
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.ac-hud-txt small {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: #fbbf24;
}
.ac-hud-txt b {
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.ac-hud-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}
.ac-hud-btn {
  padding: 7px 12px;
  border-radius: 6px;
  border: 1px solid rgba(255, 255, 255, 0.24);
  background: rgba(255, 255, 255, 0.08);
  color: #ffffff;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}
.ac-hud-btn:hover { background: rgba(255, 255, 255, 0.18); }
.ac-hud-stop {
  background: #800b1b;
  border-color: #800b1b;
}
.ac-hud-stop:hover { background: #9f1239; }

.ac-hud-fade-enter-active,
.ac-hud-fade-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.ac-hud-fade-enter-from,
.ac-hud-fade-leave-to {
  opacity: 0;
  transform: translate(-50%, 16px);
}
</style>

<style>
.ares-agent-focus {
  outline: 2px solid #800b1b !important;
  outline-offset: 2px;
}
.ares-agent-selecting {
  background-color: rgba(37, 99, 235, 0.22) !important;
  color: #ffffff !important;
}
html:not([data-mode="dark"]) .ares-agent-selecting {
  background-color: rgba(37, 99, 235, 0.18) !important;
  color: #0f172a !important;
}
</style>
