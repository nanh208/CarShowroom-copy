// Cảnh Three.js dựng nhân vật Trợ lý ARES-Bot 3D tương tác (Chibi Racing Mecha + 8 trang phục lễ hội)

const HOLIDAY_COLORS = {
  none:        { primary: 0xc81e1e, accent: 0xf05a1a, glow: 0x38bdf8 },
  christmas:   { primary: 0xb91c1c, accent: 0x15803d, glow: 0xfde047 },
  tet:         { primary: 0xdc2626, accent: 0xfacc15, glow: 0xfde047 },
  valentine:   { primary: 0xdb2777, accent: 0xfb7185, glow: 0xf9a8d4 },
  midautumn:   { primary: 0xd97706, accent: 0xfbbf24, glow: 0xfef08a },
  halloween:   { primary: 0x7c3aed, accent: 0xea580c, glow: 0xa855f7 },
  national:    { primary: 0xdc2626, accent: 0xfacc15, glow: 0xfef08a },
  blackfriday: { primary: 0x18181b, accent: 0xf97316, glow: 0xf97316 }
}

export async function mountAssistant3D(canvas) {
  let THREE
  try {
    THREE = await import('three')
  } catch {
    return null
  }

  let renderer
  try {
    renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true, powerPreference: 'high-performance' })
  } catch {
    return null
  }

  const w = canvas.clientWidth || 150
  const h = canvas.clientHeight || 168
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
  renderer.setSize(w, h, false)
  renderer.setClearColor(0x000000, 0)

  const scene = new THREE.Scene()
  const camera = new THREE.PerspectiveCamera(34, w / h, 0.1, 40)
  camera.position.set(0, 0.72, 4.35)
  camera.lookAt(0, 0.38, 0)

  // Ánh sáng studio
  scene.add(new THREE.AmbientLight(0xffffff, 0.9))
  const hemi = new THREE.HemisphereLight(0xffffff, 0x334155, 0.9)
  scene.add(hemi)
  const keyLight = new THREE.DirectionalLight(0xffffff, 1.45)
  keyLight.position.set(2.5, 4.2, 3.5)
  scene.add(keyLight)
  const rimLight = new THREE.PointLight(0x38bdf8, 1.8, 10)
  rimLight.position.set(-2.2, 1.2, 1.8)
  scene.add(rimLight)

  // Vật liệu dùng chung
  const shellMat = new THREE.MeshStandardMaterial({ color: 0xf8fafc, metalness: 0.25, roughness: 0.25 })
  const darkMat = new THREE.MeshStandardMaterial({ color: 0x18181b, metalness: 0.45, roughness: 0.35 })
  const visorMat = new THREE.MeshPhysicalMaterial({ color: 0x090d16, metalness: 0.2, roughness: 0.08, clearcoat: 1.0 })
  const primaryMat = new THREE.MeshStandardMaterial({ color: 0xc81e1e, metalness: 0.35, roughness: 0.25 })
  const accentMat = new THREE.MeshStandardMaterial({ color: 0xf05a1a, metalness: 0.4, roughness: 0.25 })
  const eyeMat = new THREE.MeshBasicMaterial({ color: 0x38bdf8 })
  const coreMat = new THREE.MeshStandardMaterial({ color: 0x38bdf8, emissive: 0x38bdf8, emissiveIntensity: 1.2, roughness: 0.2 })

  const root = new THREE.Group()
  scene.add(root)

  // Thân trên & ngực
  const torso = new THREE.Group()
  root.add(torso)

  const chestGeo = new THREE.CylinderGeometry(0.46, 0.36, 0.68, 24)
  const chest = new THREE.Mesh(chestGeo, shellMat)
  chest.position.y = 0.02
  torso.add(chest)

  const belt = new THREE.Mesh(new THREE.CylinderGeometry(0.39, 0.37, 0.14, 24), primaryMat)
  belt.position.y = -0.22
  torso.add(belt)

  const shoulderTrim = new THREE.Mesh(new THREE.TorusGeometry(0.44, 0.05, 12, 28), primaryMat)
  shoulderTrim.rotation.x = Math.PI / 2
  shoulderTrim.position.y = 0.26
  torso.add(shoulderTrim)

  const chestCore = new THREE.Mesh(new THREE.CylinderGeometry(0.13, 0.13, 0.08, 18), coreMat)
  chestCore.rotation.x = Math.PI / 2
  chestCore.position.set(0, 0.06, 0.42)
  torso.add(chestCore)

  // Đế phản lực hover
  const thrusterRing = new THREE.Mesh(new THREE.TorusGeometry(0.3, 0.045, 12, 26), accentMat)
  thrusterRing.rotation.x = Math.PI / 2
  thrusterRing.position.y = -0.38
  torso.add(thrusterRing)

  const jetFlame = new THREE.Mesh(
    new THREE.ConeGeometry(0.22, 0.42, 18),
    new THREE.MeshBasicMaterial({ color: 0x38bdf8, transparent: true, opacity: 0.65 })
  )
  jetFlame.rotation.x = Math.PI
  jetFlame.position.y = -0.62
  torso.add(jetFlame)

  // Hai cánh tay có khớp vai
  function makeArm(side) {
    const pivot = new THREE.Group()
    pivot.position.set(side * 0.56, 0.22, 0)
    const paul = new THREE.Mesh(new THREE.SphereGeometry(0.15, 16, 16), primaryMat)
    pivot.add(paul)
    const arm = new THREE.Mesh(new THREE.CapsuleGeometry(0.095, 0.26, 8, 14), shellMat)
    arm.position.y = -0.22
    pivot.add(arm)
    const glove = new THREE.Mesh(new THREE.SphereGeometry(0.125, 14, 14), darkMat)
    glove.position.y = -0.4
    pivot.add(glove)
    return pivot
  }
  const leftArm = makeArm(-1)
  const rightArm = makeArm(1)
  torso.add(leftArm, rightArm)

  // Đầu mũ bảo hiểm Racing có visor + mắt LED
  const head = new THREE.Group()
  head.position.set(0, 0.72, 0)
  torso.add(head)

  const helmet = new THREE.Mesh(new THREE.SphereGeometry(0.54, 28, 24), shellMat)
  helmet.scale.set(1.06, 0.94, 1.0)
  head.add(helmet)

  const stripe = new THREE.Mesh(new THREE.BoxGeometry(0.16, 0.95, 0.92), primaryMat)
  stripe.position.set(0, 0.07, -0.04)
  head.add(stripe)

  const earL = new THREE.Mesh(new THREE.CylinderGeometry(0.16, 0.16, 0.1, 18), accentMat)
  earL.rotation.z = Math.PI / 2
  earL.position.set(-0.56, 0, 0)
  const earR = earL.clone()
  earR.position.x = 0.56
  head.add(earL, earR)

  const visor = new THREE.Mesh(new THREE.SphereGeometry(0.46, 24, 18, 0, Math.PI * 2, 0.4, 1.3), visorMat)
  visor.scale.set(1.06, 0.74, 0.65)
  visor.position.set(0, -0.01, 0.28)
  head.add(visor)

  const eyeL = new THREE.Mesh(new THREE.CapsuleGeometry(0.055, 0.08, 6, 12), eyeMat)
  eyeL.position.set(-0.17, 0.0, 0.52)
  const eyeR = eyeL.clone()
  eyeR.position.x = 0.17
  head.add(eyeL, eyeR)

  // Ăng-ten trên đỉnh
  const antennaStem = new THREE.Mesh(new THREE.CylinderGeometry(0.02, 0.028, 0.26, 8), darkMat)
  antennaStem.position.set(0.24, 0.54, -0.05)
  const antennaOrb = new THREE.Mesh(new THREE.SphereGeometry(0.065, 12, 12), coreMat)
  antennaOrb.position.set(0.24, 0.68, -0.05)
  head.add(antennaStem, antennaOrb)

  // Nhóm phụ kiện 3D theo ngày lễ
  const costumeGroup = new THREE.Group()
  head.add(costumeGroup)

  const orbitGroup = new THREE.Group()
  root.add(orbitGroup)

  function clearGroup(grp) {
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

  function makeStarMesh(colorHex, size = 0.16) {
    const shape = new THREE.Shape()
    for (let i = 0; i < 10; i++) {
      const r = i % 2 === 0 ? size : size * 0.42
      const a = (i * Math.PI) / 5 + Math.PI / 2
      if (i === 0) shape.moveTo(Math.cos(a) * r, Math.sin(a) * r)
      else shape.lineTo(Math.cos(a) * r, Math.sin(a) * r)
    }
    shape.closePath()
    return new THREE.Mesh(
      new THREE.ExtrudeGeometry(shape, { depth: 0.04, bevelEnabled: false }),
      new THREE.MeshStandardMaterial({ color: colorHex, emissive: colorHex, emissiveIntensity: 0.45 })
    )
  }

  let currentHoliday = 'none'
  function setHoliday(h) {
    const key = HOLIDAY_COLORS[h] ? h : 'none'
    currentHoliday = key
    const pal = HOLIDAY_COLORS[key]
    primaryMat.color.setHex(pal.primary)
    accentMat.color.setHex(pal.accent)
    eyeMat.color.setHex(pal.glow)
    coreMat.color.setHex(pal.glow)
    coreMat.emissive.setHex(pal.glow)
    jetFlame.material.color.setHex(pal.glow)
    rimLight.color.setHex(pal.glow)

    clearGroup(costumeGroup)
    clearGroup(orbitGroup)

    if (key === 'christmas') {
      const brim = new THREE.Mesh(new THREE.TorusGeometry(0.42, 0.11, 12, 24), new THREE.MeshStandardMaterial({ color: 0xffffff, roughness: 0.7 }))
      brim.rotation.x = Math.PI / 2
      brim.position.set(0, 0.42, 0)
      const cone = new THREE.Mesh(new THREE.ConeGeometry(0.41, 0.72, 20), new THREE.MeshStandardMaterial({ color: 0xb91c1c, roughness: 0.4 }))
      cone.position.set(-0.04, 0.74, -0.03)
      cone.rotation.z = 0.18
      const pom = new THREE.Mesh(new THREE.SphereGeometry(0.11, 14, 14), new THREE.MeshStandardMaterial({ color: 0xffffff, roughness: 0.7 }))
      pom.position.set(-0.14, 1.07, -0.03)
      costumeGroup.add(brim, cone, pom)
    } else if (key === 'tet') {
      const crown = new THREE.Mesh(new THREE.CylinderGeometry(0.36, 0.42, 0.24, 22), new THREE.MeshStandardMaterial({ color: 0xc81e1e, roughness: 0.35 }))
      crown.position.y = 0.52
      const trim = new THREE.Mesh(new THREE.TorusGeometry(0.4, 0.05, 10, 24), new THREE.MeshStandardMaterial({ color: 0xfacc15, metalness: 0.7, roughness: 0.2 }))
      trim.rotation.x = Math.PI / 2
      trim.position.y = 0.43
      const coin = new THREE.Mesh(new THREE.CylinderGeometry(0.12, 0.12, 0.04, 18), new THREE.MeshStandardMaterial({ color: 0xfacc15, emissive: 0xd97706, emissiveIntensity: 0.35, metalness: 0.8 }))
      coin.rotation.x = Math.PI / 2
      coin.position.set(0, 0.54, 0.38)
      costumeGroup.add(crown, trim, coin)
      // 2 bao lì xì bay quanh
      for (const sx of [-0.95, 0.95]) {
        const env = new THREE.Mesh(new THREE.BoxGeometry(0.16, 0.24, 0.04), new THREE.MeshStandardMaterial({ color: 0xdc2626, emissive: 0x991b1b, emissiveIntensity: 0.25 }))
        env.position.set(sx, 0.45, 0.1)
        orbitGroup.add(env)
      }
    } else if (key === 'valentine') {
      const heartShape = new THREE.Shape()
      heartShape.moveTo(0, -0.14)
      heartShape.bezierCurveTo(-0.22, 0.02, -0.16, 0.24, 0, 0.12)
      heartShape.bezierCurveTo(0.16, 0.24, 0.22, 0.02, 0, -0.14)
      const hMesh = new THREE.Mesh(
        new THREE.ExtrudeGeometry(heartShape, { depth: 0.07, bevelEnabled: true, bevelThickness: 0.02, bevelSize: 0.02 }),
        new THREE.MeshStandardMaterial({ color: 0xf43f5e, emissive: 0xdb2777, emissiveIntensity: 0.6 })
      )
      hMesh.position.set(0, 0.72, -0.02)
      costumeGroup.add(hMesh)
    } else if (key === 'midautumn') {
      const lantern = new THREE.Mesh(new THREE.SphereGeometry(0.17, 14, 14), new THREE.MeshStandardMaterial({ color: 0xf59e0b, emissive: 0xfde047, emissiveIntensity: 0.9 }))
      lantern.scale.set(0.95, 1.2, 0.95)
      lantern.position.set(-0.92, 0.62, 0.15)
      const star = makeStarMesh(0xfde047, 0.16)
      star.position.set(0.92, 0.55, 0.1)
      orbitGroup.add(lantern, star)
    } else if (key === 'halloween') {
      const brim = new THREE.Mesh(new THREE.CylinderGeometry(0.68, 0.7, 0.05, 24), new THREE.MeshStandardMaterial({ color: 0x1f1635, roughness: 0.45 }))
      brim.position.y = 0.46
      const band = new THREE.Mesh(new THREE.CylinderGeometry(0.36, 0.39, 0.1, 20), new THREE.MeshStandardMaterial({ color: 0xea580c, emissive: 0x9a3412, emissiveIntensity: 0.3 }))
      band.position.y = 0.52
      const cone = new THREE.Mesh(new THREE.ConeGeometry(0.36, 0.8, 20), new THREE.MeshStandardMaterial({ color: 0x4c1d95, roughness: 0.4 }))
      cone.position.set(0, 0.9, -0.04)
      cone.rotation.x = -0.16
      costumeGroup.add(brim, band, cone)
    } else if (key === 'national') {
      const beret = new THREE.Mesh(new THREE.CylinderGeometry(0.44, 0.42, 0.16, 22), new THREE.MeshStandardMaterial({ color: 0xdc2626, roughness: 0.35 }))
      beret.position.set(0.03, 0.5, 0)
      beret.rotation.z = -0.12
      const star = makeStarMesh(0xfacc15, 0.13)
      star.position.set(0.04, 0.5, 0.41)
      costumeGroup.add(beret, star)
    } else if (key === 'blackfriday') {
      const wingL = new THREE.Mesh(new THREE.BoxGeometry(0.12, 0.52, 0.38), new THREE.MeshStandardMaterial({ color: 0xf97316, emissive: 0xea580c, emissiveIntensity: 0.65 }))
      wingL.position.set(-0.62, 0.25, -0.25)
      wingL.rotation.z = 0.42
      const wingR = wingL.clone()
      wingR.position.x = 0.62
      wingR.rotation.z = -0.42
      orbitGroup.add(wingL, wingR)
    }
  }

  let mood = 'idle'
  let lookX = 0, lookY = 0
  let velX = 0, velY = 0
  let t = 0
  let raf = 0

  function animate() {
    raf = requestAnimationFrame(animate)
    if (document.hidden) return
    t += 0.035

    // Nhịp thở/bay lơ lửng
    const bobSpeed = mood === 'walk' ? 2.4 : mood === 'celebrate' ? 3.5 : 1.1
    const bobAmp = mood === 'celebrate' ? 0.13 : 0.065
    torso.position.y = Math.sin(t * bobSpeed) * bobAmp

    // Nghiêng theo vận tốc khi đi dạo
    const targetTiltZ = THREE.MathUtils.clamp(-velX * 0.08, -0.32, 0.32)
    const targetTiltX = THREE.MathUtils.clamp(velY * 0.04, -0.18, 0.18)
    torso.rotation.z += (targetTiltZ - torso.rotation.z) * 0.12
    torso.rotation.x += (targetTiltX - torso.rotation.x) * 0.12

    // Xoay đầu nhìn theo con trỏ chuột
    head.rotation.y += (THREE.MathUtils.clamp(lookX * 0.55, -0.6, 0.6) - head.rotation.y) * 0.12
    head.rotation.x += (THREE.MathUtils.clamp(lookY * 0.35, -0.35, 0.35) - head.rotation.x) * 0.12

    // Hoạt ảnh mắt & tay theo mood
    eyeL.scale.set(1, 1, 1); eyeR.scale.set(1, 1, 1)
    if (Math.sin(t * 0.7) > 0.985) { eyeL.scale.y = 0.15; eyeR.scale.y = 0.15 } // chớp mắt

    if (mood === 'wave') {
      rightArm.rotation.z += (2.3 + Math.sin(t * 6) * 0.45 - rightArm.rotation.z) * 0.25
      leftArm.rotation.z += (-0.25 - leftArm.rotation.z) * 0.18
      root.rotation.y += (0 - root.rotation.y) * 0.15
    } else if (mood === 'celebrate') {
      rightArm.rotation.z += (2.5 + Math.sin(t * 7) * 0.3 - rightArm.rotation.z) * 0.25
      leftArm.rotation.z += (-2.5 - Math.sin(t * 7) * 0.3 - leftArm.rotation.z) * 0.25
      root.rotation.y += 0.12
    } else if (mood === 'point') {
      rightArm.rotation.z += (1.35 - rightArm.rotation.z) * 0.2
      rightArm.rotation.x += (-0.4 - rightArm.rotation.x) * 0.2
      leftArm.rotation.z += (-0.25 - leftArm.rotation.z) * 0.18
      root.rotation.y += (0.25 - root.rotation.y) * 0.12
    } else if (mood === 'think') {
      rightArm.rotation.z += (0.9 - rightArm.rotation.z) * 0.15
      head.rotation.z += (0.16 - head.rotation.z) * 0.12
      antennaOrb.scale.setScalar(1 + Math.sin(t * 5) * 0.35)
    } else if (mood === 'happy') {
      eyeL.scale.set(1.2, 0.65, 1); eyeR.scale.set(1.2, 0.65, 1)
      rightArm.rotation.z += (0.55 + Math.sin(t * 4) * 0.2 - rightArm.rotation.z) * 0.18
      leftArm.rotation.z += (-0.55 - Math.sin(t * 4) * 0.2 - leftArm.rotation.z) * 0.18
      root.rotation.y += (Math.sin(t * 2) * 0.2 - root.rotation.y) * 0.12
    } else if (mood === 'walk') {
      rightArm.rotation.x += (Math.sin(t * 5) * 0.45 - rightArm.rotation.x) * 0.2
      leftArm.rotation.x += (-Math.sin(t * 5) * 0.45 - leftArm.rotation.x) * 0.2
      rightArm.rotation.z += (0.28 - rightArm.rotation.z) * 0.15
      leftArm.rotation.z += (-0.28 - leftArm.rotation.z) * 0.15
      root.rotation.y += (THREE.MathUtils.clamp(velX * 0.1, -0.5, 0.5) - root.rotation.y) * 0.1
    } else {
      head.rotation.z += (0 - head.rotation.z) * 0.12
      rightArm.rotation.x += (0 - rightArm.rotation.x) * 0.12
      leftArm.rotation.x += (0 - leftArm.rotation.x) * 0.12
      rightArm.rotation.z += (0.22 + Math.sin(t) * 0.08 - rightArm.rotation.z) * 0.12
      leftArm.rotation.z += (-0.22 - Math.sin(t) * 0.08 - leftArm.rotation.z) * 0.12
      root.rotation.y += (Math.sin(t * 0.6) * 0.18 - root.rotation.y) * 0.08
      antennaOrb.scale.setScalar(1)
    }

    // Quay phụ kiện quỹ đạo lễ hội & ngọn lửa động cơ
    orbitGroup.rotation.y = t * 0.8
    jetFlame.scale.set(1 + Math.sin(t * 9) * 0.08, 0.9 + Math.cos(t * 11) * 0.22, 1)

    renderer.render(scene, camera)
  }

  animate()

  return {
    setMood(m) { mood = m || 'idle' },
    setLookTarget(nx, ny) { lookX = nx; lookY = ny },
    setVelocity(vx, vy) { velX = vx; velY = vy },
    setHoliday(h) { if (h !== currentHoliday) setHoliday(h) },
    dispose() {
      cancelAnimationFrame(raf)
      clearGroup(scene)
      renderer.dispose()
    }
  }
}
