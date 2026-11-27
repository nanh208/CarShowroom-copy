// Sân khấu Three.js + @pixiv/three-vrm nạp model VRM thật từ D:\Airi (AvatarSample_A / B + idle_loop.vrma)
// Hỗ trợ tỷ lệ Chibi, hệ khớp chuyển động toàn thân (vai/khuỷu/tay/hông/đầu gối/cổ/đầu),
// SpringBone vật lý tóc/váy, chớp mắt, nhép miệng AI & phụ kiện 3D ngày lễ gắn theo xương đầu.

const HOLIDAY_COLORS = {
  none:        { accent: 0xf05a1a, glow: 0x38bdf8 },
  christmas:   { accent: 0xb91c1c, glow: 0xfde047 },
  tet:         { accent: 0xdc2626, glow: 0xfacc15 },
  spring:      { accent: 0xec4899, glow: 0xfbcfe8 },
  valentine:   { accent: 0xdb2777, glow: 0xf9a8d4 },
  midautumn:   { accent: 0xd97706, glow: 0xfef08a },
  halloween:   { accent: 0xea580c, glow: 0xa855f7 },
  national:    { accent: 0xdc2626, glow: 0xfacc15 },
  blackfriday: { accent: 0xf97316, glow: 0xef4444 },
  kitty:       { accent: 0xdb2777, glow: 0xfbcfe8 }
}

const MODEL_PATHS = {
  a: '/models/airi-chibi.vrm',
  b: '/models/airi-alt.vrm'
}

export async function mountAssistant3D(canvas, options = {}) {
  let THREE, GLTFLoader, VRMLoaderPlugin, VRMUtils, VRMAnimationLoaderPlugin, createVRMAnimationClip
  try {
    THREE = await import('three')
    ;({ GLTFLoader } = await import('three/examples/jsm/loaders/GLTFLoader.js'))
    ;({ VRMLoaderPlugin, VRMUtils } = await import('@pixiv/three-vrm'))
    ;({ VRMAnimationLoaderPlugin, createVRMAnimationClip } = await import('@pixiv/three-vrm-animation'))
  } catch (e) {
    console.warn('3D VRM libs load error:', e)
    return null
  }

  let renderer
  try {
    renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true, powerPreference: 'high-performance' })
  } catch {
    return null
  }

  const w = canvas.clientWidth || 184
  const h = canvas.clientHeight || 236
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
  renderer.setSize(w, h, false)
  renderer.setClearColor(0x000000, 0)
  if ('outputColorSpace' in renderer) renderer.outputColorSpace = THREE.SRGBColorSpace

  const scene = new THREE.Scene()
  const camera = new THREE.PerspectiveCamera(27, w / h, 0.1, 30)
  camera.position.set(0, 0.94, 3.45)
  camera.lookAt(0, 0.86, 0)

  // Ánh sáng studio anime mềm mại + đèn viền đổi màu theo lễ hội
  scene.add(new THREE.AmbientLight(0xffffff, 1.15))
  scene.add(new THREE.HemisphereLight(0xffffff, 0x475569, 0.9))
  const keyLight = new THREE.DirectionalLight(0xffffff, 1.45)
  keyLight.position.set(1.8, 3.2, 3.4)
  scene.add(keyLight)
  const rimLight = new THREE.PointLight(0x38bdf8, 1.35, 10)
  rimLight.position.set(-1.9, 1.6, -1.2)
  scene.add(rimLight)

  const stageRoot = new THREE.Group()
  scene.add(stageRoot)

  const orbitGroup = new THREE.Group()
  stageRoot.add(orbitGroup)

  const costumeGroup = new THREE.Group()

  const loader = new GLTFLoader()
  loader.register(parser => new VRMLoaderPlugin(parser))
  loader.register(parser => new VRMAnimationLoaderPlugin(parser))

  // Nạp clip idle_loop.vrma dùng chung
  let vrmAnim = null
  const loadIdleAnim = async () => {
    if (vrmAnim) return vrmAnim
    try {
      const animGltf = await loader.loadAsync('/models/idle_loop.vrma')
      vrmAnim = animGltf.userData?.vrmAnimations?.[0] || null
    } catch (e) {
      console.warn('VRMA load skipped:', e)
    }
    return vrmAnim
  }

  let currentVrm = null
  let mixer = null
  let idleAction = null
  let currentModelKey = options.modelVariant === 'b' ? 'b' : 'a'
  let chibiMode = options.chibiMode !== false
  let currentHoliday = options.holiday || 'none'
  let disposed = false
  let loadingToken = 0

  // Trạng thái khớp (lưu góc hiện tại để nội suy mượt qua mọi chuyển trạng thái)
  const joints = {}
  const baseHipsY = { val: 0.85 }

  function clearThreeGroup(grp) {
    while (grp.children.length) {
      const c = grp.children.pop()
      c.traverse(obj => {
        if (obj.geometry) obj.geometry.dispose()
        if (obj.material) {
          if (Array.isArray(obj.material)) obj.material.forEach(m => m.dispose())
          else obj.material.dispose()
        }
      })
    }
  }

  function makeStarMesh(colorHex, size = 0.08) {
    const shape = new THREE.Shape()
    for (let i = 0; i < 10; i++) {
      const r = i % 2 === 0 ? size : size * 0.42
      const a = (i * Math.PI) / 5 + Math.PI / 2
      if (i === 0) shape.moveTo(Math.cos(a) * r, Math.sin(a) * r)
      else shape.lineTo(Math.cos(a) * r, Math.sin(a) * r)
    }
    shape.closePath()
    return new THREE.Mesh(
      new THREE.ExtrudeGeometry(shape, { depth: 0.02, bevelEnabled: false }),
      new THREE.MeshStandardMaterial({ color: colorHex, emissive: colorHex, emissiveIntensity: 0.5 })
    )
  }

  function applyChibiProportions() {
    if (!currentVrm?.humanoid) return
    const rawHead = currentVrm.humanoid.getRawBoneNode('head')
    if (rawHead) {
      rawHead.scale.setScalar(chibiMode ? 1.24 : 1.0)
    }
    stageRoot.scale.setScalar(chibiMode ? 0.94 : 1.0)
    costumeGroup.position.set(0, chibiMode ? 0.21 : 0.19, 0.01)
    costumeGroup.scale.setScalar(chibiMode ? 1.08 : 0.96)
  }

  function buildHolidayAccessory(h) {
    const key = HOLIDAY_COLORS[h] ? h : 'none'
    currentHoliday = key
    const pal = HOLIDAY_COLORS[key]
    rimLight.color.setHex(pal.glow)

    clearThreeGroup(costumeGroup)
    clearThreeGroup(orbitGroup)

    if (key === 'christmas') {
      const brim = new THREE.Mesh(new THREE.TorusGeometry(0.145, 0.036, 12, 24), new THREE.MeshStandardMaterial({ color: 0xffffff, roughness: 0.7 }))
      brim.rotation.x = Math.PI / 2
      const cone = new THREE.Mesh(new THREE.ConeGeometry(0.142, 0.27, 20), new THREE.MeshStandardMaterial({ color: 0xb91c1c, roughness: 0.4 }))
      cone.position.set(-0.02, 0.12, -0.01)
      cone.rotation.z = 0.22
      const pom = new THREE.Mesh(new THREE.SphereGeometry(0.042, 12, 12), new THREE.MeshStandardMaterial({ color: 0xffffff, roughness: 0.65 }))
      pom.position.set(-0.055, 0.25, -0.01)
      costumeGroup.add(brim, cone, pom)
    } else if (key === 'tet') {
      const crown = new THREE.Mesh(new THREE.CylinderGeometry(0.125, 0.145, 0.09, 22), new THREE.MeshStandardMaterial({ color: 0xc81e1e, roughness: 0.35 }))
      crown.position.y = 0.03
      const trim = new THREE.Mesh(new THREE.TorusGeometry(0.142, 0.02, 10, 24), new THREE.MeshStandardMaterial({ color: 0xfacc15, metalness: 0.7, roughness: 0.2 }))
      trim.rotation.x = Math.PI / 2
      const coin = new THREE.Mesh(new THREE.CylinderGeometry(0.042, 0.042, 0.016, 16), new THREE.MeshStandardMaterial({ color: 0xfacc15, emissive: 0xd97706, emissiveIntensity: 0.35 }))
      coin.rotation.x = Math.PI / 2
      coin.position.set(0, 0.04, 0.13)
      costumeGroup.add(crown, trim, coin)
      for (const sx of [-0.52, 0.52]) {
        const env = new THREE.Mesh(new THREE.BoxGeometry(0.1, 0.15, 0.02), new THREE.MeshStandardMaterial({ color: 0xdc2626, emissive: 0x991b1b, emissiveIntensity: 0.3 }))
        env.position.set(sx, 0.95, 0.05)
        orbitGroup.add(env)
      }
    } else if (key === 'valentine') {
      const heart = new THREE.Shape()
      heart.moveTo(0, -0.05)
      heart.bezierCurveTo(-0.08, 0.01, -0.06, 0.09, 0, 0.045)
      heart.bezierCurveTo(0.06, 0.09, 0.08, 0.01, 0, -0.05)
      const hMesh = new THREE.Mesh(
        new THREE.ExtrudeGeometry(heart, { depth: 0.025, bevelEnabled: true, bevelThickness: 0.008, bevelSize: 0.008 }),
        new THREE.MeshStandardMaterial({ color: 0xf43f5e, emissive: 0xdb2777, emissiveIntensity: 0.55 })
      )
      hMesh.position.set(0, 0.12, 0)
      costumeGroup.add(hMesh)
    } else if (key === 'midautumn') {
      const lantern = new THREE.Mesh(new THREE.SphereGeometry(0.09, 14, 14), new THREE.MeshStandardMaterial({ color: 0xf59e0b, emissive: 0xfde047, emissiveIntensity: 0.9 }))
      lantern.scale.set(0.95, 1.2, 0.95)
      lantern.position.set(-0.52, 1.05, 0.08)
      const star = makeStarMesh(0xfde047, 0.085)
      star.position.set(0.52, 1.0, 0.06)
      orbitGroup.add(lantern, star)
    } else if (key === 'halloween') {
      const brim = new THREE.Mesh(new THREE.CylinderGeometry(0.24, 0.25, 0.02, 24), new THREE.MeshStandardMaterial({ color: 0x1f1635, roughness: 0.45 }))
      const band = new THREE.Mesh(new THREE.CylinderGeometry(0.125, 0.135, 0.04, 20), new THREE.MeshStandardMaterial({ color: 0xea580c, emissive: 0x9a3412, emissiveIntensity: 0.35 }))
      band.position.y = 0.025
      const cone = new THREE.Mesh(new THREE.ConeGeometry(0.125, 0.28, 20), new THREE.MeshStandardMaterial({ color: 0x4c1d95, roughness: 0.4 }))
      cone.position.set(0, 0.16, -0.02)
      cone.rotation.x = -0.15
      costumeGroup.add(brim, band, cone)
    } else if (key === 'spring') {
      const petalColor = 0xf472b6
      for (let i = 0; i < 5; i++) {
        const a = (i * Math.PI * 2) / 5
        const petal = new THREE.Mesh(new THREE.SphereGeometry(0.032, 10, 10), new THREE.MeshStandardMaterial({ color: petalColor, emissive: 0xfbcfe8, emissiveIntensity: 0.25 }))
        petal.scale.set(1.2, 0.45, 0.9)
        petal.position.set(0.11 + Math.cos(a) * 0.036, 0.06 + Math.sin(a) * 0.036, 0.04)
        costumeGroup.add(petal)
      }
      const center = new THREE.Mesh(new THREE.SphereGeometry(0.018, 10, 10), new THREE.MeshStandardMaterial({ color: 0xfde047 }))
      center.position.set(0.11, 0.06, 0.052)
      costumeGroup.add(center)
    } else if (key === 'national') {
      const beret = new THREE.Mesh(new THREE.CylinderGeometry(0.155, 0.145, 0.065, 22), new THREE.MeshStandardMaterial({ color: 0xdc2626, roughness: 0.35 }))
      beret.position.set(0.015, 0.03, 0)
      beret.rotation.z = -0.12
      const star = makeStarMesh(0xfacc15, 0.048)
      star.position.set(0.02, 0.03, 0.145)
      costumeGroup.add(beret, star)
    } else if (key === 'blackfriday') {
      const wingL = new THREE.Mesh(new THREE.BoxGeometry(0.05, 0.32, 0.2), new THREE.MeshStandardMaterial({ color: 0xf97316, emissive: 0xea580c, emissiveIntensity: 0.65 }))
      wingL.position.set(-0.34, 0.96, -0.15)
      wingL.rotation.z = 0.35
      const wingR = wingL.clone()
      wingR.position.x = 0.34
      wingR.rotation.z = -0.35
      orbitGroup.add(wingL, wingR)
    }
  }

  async function loadModel(key = currentModelKey) {
    const token = ++loadingToken
    const url = MODEL_PATHS[key] || MODEL_PATHS.a
    currentModelKey = key === 'b' ? 'b' : 'a'

    const [gltf, anim] = await Promise.all([loader.loadAsync(url), loadIdleAnim()])
    if (disposed || token !== loadingToken) return

    // Dọn model cũ nếu đang đổi mẫu A/B
    if (currentVrm) {
      costumeGroup.removeFromParent()
      stageRoot.remove(currentVrm.scene)
      VRMUtils.deepDispose(currentVrm.scene)
      currentVrm = null
      mixer = null
      idleAction = null
    }

    const vrm = gltf.userData.vrm
    if (!vrm) throw new Error('Invalid VRM asset: ' + url)

    VRMUtils.removeUnnecessaryVertices(gltf.scene)
    try { VRMUtils.combineSkeletons(gltf.scene) } catch {}
    VRMUtils.rotateVRM0(vrm)

    vrm.scene.traverse(obj => {
      if (obj.isMesh) obj.frustumCulled = false
    })

    currentVrm = vrm
    stageRoot.add(vrm.scene)

    const normHips = vrm.humanoid.getNormalizedBoneNode('hips')
    baseHipsY.val = normHips ? normHips.position.y : 0.85

    // Gắn phụ kiện ngày lễ lên khớp đầu đã chuẩn hóa (+Z hướng mặt)
    const normHead = vrm.humanoid.getNormalizedBoneNode('head')
    if (normHead) normHead.add(costumeGroup)

    applyChibiProportions()
    buildHolidayAccessory(currentHoliday)

    // Bắt đầu animation idle_loop.vrma
    if (anim) {
      mixer = new THREE.AnimationMixer(vrm.scene)
      const clip = createVRMAnimationClip(anim, vrm)
      idleAction = mixer.clipAction(clip)
      idleAction.play()
    }

    // Đặt khớp ban đầu thẳng vào A-pose tự nhiên để tránh T-pose dù chỉ 1 frame
    const lUA = vrm.humanoid.getNormalizedBoneNode('leftUpperArm')
    const rUA = vrm.humanoid.getNormalizedBoneNode('rightUpperArm')
    if (lUA) lUA.rotation.z = -1.18
    if (rUA) rUA.rotation.z = 1.18

    options.onReady?.()
  }

  let mood = 'idle'
  let lookX = 0, lookY = 0
  let velX = 0, velY = 0
  let isDragging = false
  let talkUntil = 0
  let nextBlinkAt = 2.5
  let blinkVal = 0
  let t = 0
  let prevTime = performance.now()
  let raf = 0

  function setJointTarget(boneName, rx, ry, rz, alpha) {
    const b = currentVrm?.humanoid?.getNormalizedBoneNode(boneName)
    if (!b) return
    const st = joints[boneName] || (joints[boneName] = { x: b.rotation.x, y: b.rotation.y, z: b.rotation.z })
    st.x += (rx - st.x) * alpha
    st.y += (ry - st.y) * alpha
    st.z += (rz - st.z) * alpha
    b.rotation.set(st.x, st.y, st.z)
  }

  function setExpr(name, value) {
    const em = currentVrm?.expressionManager
    if (!em) return
    const mapFallback = { happy: 'joy', relaxed: 'fun', sad: 'sorrow' }
    if (em.getExpression(name)) em.setValue(name, value)
    else if (mapFallback[name] && em.getExpression(mapFallback[name])) em.setValue(mapFallback[name], value)
  }

  function animate() {
    raf = requestAnimationFrame(animate)
    if (disposed || document.hidden || !currentVrm) return

    const now = performance.now()
    const dt = Math.min(0.05, (now - prevTime) / 1000)
    prevTime = now
    t += dt

    const procedural = isDragging || mood !== 'idle' || !idleAction
    if (idleAction) {
      idleAction.setEffectiveWeight(procedural ? 0.0 : 1.0)
      mixer?.update(dt)
    }

    const alpha = Math.min(1, dt * 11)
    const speedRatio = Math.min(1.5, Math.hypot(velX, velY) / 4.5)

    // 1. Điều khiển khớp theo trạng thái
    const hips = currentVrm.humanoid.getNormalizedBoneNode('hips')
    let rootYaw = Math.sin(t * 0.7) * 0.08
    let hipsOffsetY = 0

    if (isDragging) {
      // Kéo thả: chân đá lơ lửng, hai tay giơ lên ngạc nhiên
      const kick = Math.sin(t * 14)
      setJointTarget('spine', -0.06, 0, Math.sin(t * 6) * 0.05, alpha)
      setJointTarget('chest', -0.05, 0, 0, alpha)
      setJointTarget('leftUpperArm', -0.4, 0.2, -0.35 + kick * 0.18, alpha)
      setJointTarget('rightUpperArm', -0.4, -0.2, 0.35 + kick * 0.18, alpha)
      setJointTarget('leftLowerArm', 0, -0.7, -0.15, alpha)
      setJointTarget('rightLowerArm', 0, 0.7, 0.15, alpha)
      setJointTarget('leftUpperLeg', -0.35 + kick * 0.38, 0, 0.08, alpha)
      setJointTarget('rightUpperLeg', -0.35 - kick * 0.38, 0, -0.08, alpha)
      setJointTarget('leftLowerLeg', 0.55 - kick * 0.25, 0, 0, alpha)
      setJointTarget('rightLowerLeg', 0.55 + kick * 0.25, 0, 0, alpha)
      hipsOffsetY = 0.04
    } else if (mood === 'walk') {
      // Bước đi bộ 2 chân linh hoạt khi đi dạo quanh trang web
      const stride = t * (5.8 + speedRatio * 2.5)
      const sw = Math.sin(stride)
      const cw = Math.cos(stride)
      rootYaw = THREE.MathUtils.clamp(velX * 0.16, -0.58, 0.58)
      hipsOffsetY = Math.abs(cw) * 0.032 - 0.015

      setJointTarget('spine', 0.07, -sw * 0.06, sw * 0.03, alpha)
      setJointTarget('chest', 0.04, sw * 0.08, 0, alpha)
      setJointTarget('leftUpperArm', 0, sw * 0.42, -1.12, alpha)
      setJointTarget('rightUpperArm', 0, sw * 0.42, 1.12, alpha)
      setJointTarget('leftLowerArm', 0, -0.38 - Math.max(0, -sw) * 0.25, 0, alpha)
      setJointTarget('rightLowerArm', 0, 0.38 + Math.max(0, sw) * 0.25, 0, alpha)
      setJointTarget('leftUpperLeg', -sw * 0.52, 0, 0.03, alpha)
      setJointTarget('rightUpperLeg', sw * 0.52, 0, -0.03, alpha)
      setJointTarget('leftLowerLeg', Math.max(0.06, cw * 0.62 + 0.22), 0, 0, alpha)
      setJointTarget('rightLowerLeg', Math.max(0.06, -cw * 0.62 + 0.22), 0, 0, alpha)
    } else if (mood === 'wave') {
      // Vẫy tay chào đáng yêu
      setJointTarget('spine', 0, 0.06, -0.04, alpha)
      setJointTarget('chest', 0, 0.08, -0.03, alpha)
      setJointTarget('leftUpperArm', 0, 0.12, -1.24, alpha)
      setJointTarget('leftLowerArm', 0, -0.4, 0, alpha)
      setJointTarget('rightUpperArm', -0.25, 0.35, -0.45 + Math.sin(t * 7.5) * 0.28, alpha)
      setJointTarget('rightLowerArm', 0, 1.25 + Math.sin(t * 7.5) * 0.35, 0.2, alpha)
      setJointTarget('leftUpperLeg', -0.04, 0, 0.04, alpha)
      setJointTarget('rightUpperLeg', 0.04, 0, -0.04, alpha)
      setJointTarget('leftLowerLeg', 0.08, 0, 0, alpha)
      setJointTarget('rightLowerLeg', 0.05, 0, 0, alpha)
    } else if (mood === 'celebrate') {
      // Nhảy ăn mừng khi thêm giỏ hàng / biểu diễn
      const bounce = Math.abs(Math.sin(t * 7.5))
      hipsOffsetY = bounce * 0.14
      rootYaw = Math.sin(t * 3.8) * 0.42
      setJointTarget('spine', -0.05, 0, 0, alpha)
      setJointTarget('chest', -0.06, 0, 0, alpha)
      setJointTarget('leftUpperArm', 0, -0.25, 0.42 + Math.sin(t * 9) * 0.22, alpha)
      setJointTarget('rightUpperArm', 0, 0.25, -0.42 - Math.sin(t * 9) * 0.22, alpha)
      setJointTarget('leftLowerArm', 0, -0.55, 0, alpha)
      setJointTarget('rightLowerArm', 0, 0.55, 0, alpha)
      setJointTarget('leftUpperLeg', -0.18 * bounce, 0, 0.08, alpha)
      setJointTarget('rightUpperLeg', -0.18 * bounce, 0, -0.08, alpha)
      setJointTarget('leftLowerLeg', 0.32 * bounce, 0, 0, alpha)
      setJointTarget('rightLowerLeg', 0.32 * bounce, 0, 0, alpha)
    } else if (mood === 'think') {
      // Chống cằm suy tư
      setJointTarget('spine', 0.03, -0.08, 0.04, alpha)
      setJointTarget('chest', 0.04, -0.06, 0.04, alpha)
      setJointTarget('leftUpperArm', 0, 0.15, -1.22, alpha)
      setJointTarget('leftLowerArm', 0, -0.45, 0, alpha)
      setJointTarget('rightUpperArm', -0.45, 0.85, 0.52, alpha)
      setJointTarget('rightLowerArm', 0, 1.55, 0.3, alpha)
      setJointTarget('leftUpperLeg', 0, 0, 0.04, alpha)
      setJointTarget('rightUpperLeg', 0, 0, -0.04, alpha)
      setJointTarget('leftLowerLeg', 0.04, 0, 0, alpha)
      setJointTarget('rightLowerLeg', 0.04, 0, 0, alpha)
    } else if (mood === 'point') {
      // Chỉ tay hướng về mục tiêu trên trang
      rootYaw = -0.26
      setJointTarget('spine', 0.04, -0.15, 0, alpha)
      setJointTarget('chest', 0.04, -0.12, 0, alpha)
      setJointTarget('leftUpperArm', 0, 0.12, -1.25, alpha)
      setJointTarget('leftLowerArm', 0, -0.3, 0, alpha)
      setJointTarget('rightUpperArm', -0.1, 1.15, 0.08, alpha)
      setJointTarget('rightLowerArm', 0, 0.18, 0, alpha)
      setJointTarget('leftUpperLeg', -0.06, 0, 0.05, alpha)
      setJointTarget('rightUpperLeg', 0.06, 0, -0.05, alpha)
      setJointTarget('leftLowerLeg', 0.08, 0, 0, alpha)
      setJointTarget('rightLowerLeg', 0.04, 0, 0, alpha)
    } else if (mood === 'happy') {
      hipsOffsetY = Math.sin(t * 5) * 0.025
      setJointTarget('spine', -0.03, 0, Math.sin(t * 3.5) * 0.04, alpha)
      setJointTarget('chest', -0.02, 0, 0, alpha)
      setJointTarget('leftUpperArm', 0, -0.45, -0.88, alpha)
      setJointTarget('rightUpperArm', 0, 0.45, 0.88, alpha)
      setJointTarget('leftLowerArm', 0, -0.95, 0, alpha)
      setJointTarget('rightLowerArm', 0, 0.95, 0, alpha)
      setJointTarget('leftUpperLeg', 0, 0, 0.03, alpha)
      setJointTarget('rightUpperLeg', 0, 0, -0.03, alpha)
      setJointTarget('leftLowerLeg', 0.05, 0, 0, alpha)
      setJointTarget('rightLowerLeg', 0.05, 0, 0, alpha)
    } else if (!idleAction) {
      // Fallback A-pose nhẹ nhàng nếu VRMA không nạp
      setJointTarget('spine', Math.sin(t * 1.4) * 0.02, 0, 0, alpha)
      setJointTarget('leftUpperArm', 0, 0.08, -1.18 + Math.sin(t * 1.6) * 0.03, alpha)
      setJointTarget('rightUpperArm', 0, -0.08, 1.18 - Math.sin(t * 1.6) * 0.03, alpha)
      setJointTarget('leftLowerArm', 0, -0.28, 0, alpha)
      setJointTarget('rightLowerArm', 0, 0.28, 0, alpha)
      setJointTarget('leftUpperLeg', 0, 0, 0.02, alpha)
      setJointTarget('rightUpperLeg', 0, 0, -0.02, alpha)
      setJointTarget('leftLowerLeg', 0.03, 0, 0, alpha)
      setJointTarget('rightLowerLeg', 0.03, 0, 0, alpha)
    }

    if (hips && procedural) {
      hips.position.y += (baseHipsY.val + hipsOffsetY - hips.position.y) * alpha
    }
    stageRoot.rotation.y += (rootYaw - stageRoot.rotation.y) * Math.min(1, dt * 8)

    // 2. Xoay cổ & đầu nhìn theo con trỏ chuột (hoạt động song song trên cả VRMA idle & procedural)
    const neck = currentVrm.humanoid.getNormalizedBoneNode('neck')
    const head = currentVrm.humanoid.getNormalizedBoneNode('head')
    const targetHeadY = THREE.MathUtils.clamp(lookX * 0.45, -0.52, 0.52)
    const targetHeadX = THREE.MathUtils.clamp(lookY * 0.3, -0.3, 0.34)
    const headTiltZ = mood === 'think' ? 0.16 : mood === 'wave' ? -0.1 : 0
    if (neck) {
      const st = joints._neck || (joints._neck = { x: 0, y: 0 })
      st.x += (targetHeadX * 0.4 - st.x) * alpha
      st.y += (targetHeadY * 0.4 - st.y) * alpha
      neck.rotation.x = st.x
      neck.rotation.y = st.y
    }
    if (head) {
      const st = joints._head || (joints._head = { x: 0, y: 0, z: 0 })
      st.x += (targetHeadX * 0.6 - st.x) * alpha
      st.y += (targetHeadY * 0.6 - st.y) * alpha
      st.z += (headTiltZ - st.z) * alpha
      head.rotation.x = st.x
      head.rotation.y = st.y
      head.rotation.z = st.z
    }

    // 3. Biểu cảm khuôn mặt: chớp mắt tự nhiên, cảm xúc & nhép miệng khi nói
    if (t >= nextBlinkAt) {
      blinkVal = 1
      nextBlinkAt = t + 2.8 + Math.random() * 2.8
    }
    blinkVal = Math.max(0, blinkVal - dt * 9)

    const isSmiling = mood === 'wave' || mood === 'happy' || mood === 'celebrate'
    setExpr('blink', isSmiling ? 0 : blinkVal)
    setExpr('happy', isSmiling ? (mood === 'celebrate' ? 0.95 : 0.78) : 0)
    setExpr('relaxed', mood === 'think' ? 0.45 : 0)

    const talking = now < talkUntil
    if (talking) {
      const lip = Math.max(0, Math.sin(t * 17)) * 0.72
      setExpr('aa', lip)
      setExpr('ih', Math.max(0, Math.cos(t * 13)) * 0.35)
    } else if (isDragging) {
      setExpr('aa', 0.48)
      setExpr('ih', 0)
    } else {
      setExpr('aa', mood === 'celebrate' ? 0.4 : 0)
      setExpr('ih', 0)
    }

    orbitGroup.rotation.y = t * 0.85

    // 4. Cập nhật VRM (SpringBone tóc/váy + normalized -> raw bone sync)
    currentVrm.update(dt)
    renderer.render(scene, camera)
  }

  try {
    await loadModel(currentModelKey)
  } catch (e) {
    console.warn('Could not load Airi VRM model:', e)
    renderer.dispose()
    return null
  }

  animate()

  return {
    setMood(m) { mood = m || 'idle' },
    setLookTarget(nx, ny) { lookX = nx; lookY = ny },
    setVelocity(vx, vy) { velX = vx; velY = vy },
    setHoliday(h) { if (h !== currentHoliday) buildHolidayAccessory(h) },
    setDragging(v) { isDragging = !!v },
    setTalking(ms = 2400) { talkUntil = performance.now() + ms },
    setChibi(v) {
      chibiMode = !!v
      applyChibiProportions()
    },
    async setModel(key) {
      const k = key === 'b' ? 'b' : 'a'
      if (k === currentModelKey && currentVrm) return
      await loadModel(k)
    },
    dispose() {
      disposed = true
      cancelAnimationFrame(raf)
      clearThreeGroup(scene)
      if (currentVrm) VRMUtils.deepDispose(currentVrm.scene)
      renderer.dispose()
    }
  }
}
