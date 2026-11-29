<template>
  <div
    ref="pageRef"
    class="atelier-about"
    :style="{
      '--pts-hex': activePaint.hex,
      '--pts-glow': activePaint.glow,
      '--pts-soft': activePaint.soft
    }"
  >
    <!-- ================= 1. ARCHITECTURAL CINEMA HERO ================= -->
    <section
      class="at-hero"
      @mousemove="onHeroMove"
      @mouseleave="resetHeroLight"
    >
      <div
        class="at-hero-backdrop"
        :style="{ transform: `scale(1.04) translate3d(${heroParallax.x}px, ${heroParallax.y}px, 0)` }"
      >
        <img src="/images/bg-pagani.jpg" alt="ARES Collector Atelier Showroom" />
      </div>
      <div class="at-hero-scrim" aria-hidden="true" />
      <div
        class="at-hero-spot"
        :style="{
          background: `radial-gradient(640px circle at ${heroLight.x}% ${heroLight.y}%, rgba(200,157,84,0.22), rgba(128,11,27,0.16) 44%, transparent 74%)`
        }"
        aria-hidden="true"
      />

      <div class="at-wrap at-hero-grid">
        <div class="at-hero-top">
          <span class="at-kicker">
            <i class="at-dot" /> ARES ATELIER &amp; MOTORSPORT GALLERY · EST. 2019
          </span>
          <span class="at-mono-loc">TP. HỒ CHÍ MINH · 08:00 – 21:00 HẰNG NGÀY</span>
        </div>

        <div class="at-hero-main">
          <div class="at-hero-copy">
            <h1>
              Nghệ thuật cơ khí.<br />
              <em>Trong từng tỷ lệ thu nhỏ.</em>
            </h1>
            <p class="at-hero-lead">
              Từ tuyệt tác Die-Cast phủ sơn theo đúng mã màu nhà máy châu Âu đến cỗ máy RC
              không chổi than bứt tốc trên đường thử 300 m² — ARES là không gian giám tuyển
              dành cho người trân trọng vẻ đẹp chuẩn xác và giá trị lưu giữ vượt thời gian.
            </p>
            <div class="at-hero-cta-row">
              <router-link to="/products" class="at-btn-primary">
                <span>Khám phá Bộ Sưu Tập</span>
                <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2"><path d="M5 12h14M13 6l6 6-6 6"/></svg>
              </router-link>
              <a href="#bang-mau" class="at-btn-link">
                Phòng sơn OEM
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 5v14M6 13l6 6 6-6"/></svg>
              </a>
              <a href="#che-tac" class="at-btn-link">
                Soi kính lúp 2.5×
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 5v14M6 13l6 6 6-6"/></svg>
              </a>
            </div>
          </div>

          <!-- Curated Featured Specimen Plate -->
          <aside class="at-hero-plate" aria-label="Hiện vật tiêu biểu">
            <div class="at-plate-thumb">
              <transition name="at-fade" mode="out-in">
                <img
                  :key="heroPlateIdx"
                  :src="HERO_PLATES[heroPlateIdx].img"
                  :alt="HERO_PLATES[heroPlateIdx].name"
                />
              </transition>
              <span class="at-plate-badge">{{ HERO_PLATES[heroPlateIdx].scale }}</span>
            </div>
            <div class="at-plate-meta">
              <small>{{ HERO_PLATES[heroPlateIdx].kicker }}</small>
              <strong>{{ HERO_PLATES[heroPlateIdx].name }}</strong>
              <div class="at-plate-nav">
                <button
                  v-for="(pl, pi) in HERO_PLATES"
                  :key="pl.code"
                  type="button"
                  :class="{ active: heroPlateIdx === pi }"
                  @click="heroPlateIdx = pi"
                >
                  {{ pl.code }}
                </button>
              </div>
            </div>
          </aside>
        </div>

        <!-- Flush Architectural Telemetry Hairline Bar -->
        <dl class="at-telemetry-strip">
          <div v-for="m in heroMetrics" :key="m.label" class="at-tele-item">
            <dt>{{ m.label }}</dt>
            <dd>{{ m.value }}</dd>
            <span>{{ m.note }}</span>
          </div>
        </dl>
      </div>
    </section>

    <!-- ================= SLIM STICKY INDEX RAIL ================= -->
    <nav class="at-index-rail" aria-label="Mục lục trang giới thiệu">
      <div class="at-rail-progress" :style="{ transform: `scaleX(${scrollProgress})` }" aria-hidden="true" />
      <div class="at-wrap at-rail-inner">
        <span class="at-rail-brand">ARES / MONOGRAPH</span>
        <div class="at-rail-links">
          <a
            v-for="ch in CHAPTERS"
            :key="ch.id"
            :href="`#${ch.id}`"
            :class="{ active: activeChapter === ch.id }"
          >
            <small>{{ ch.num }}</small> {{ ch.label }}
          </a>
        </div>
      </div>
    </nav>

    <!-- ================= 2. EDITORIAL GALLERY MANIFESTO (WARM STONE) ================= -->
    <section id="triet-ly" class="at-sec at-sec-stone at-reveal">
      <div class="at-wrap at-manifesto-spread">
        <div class="at-man-copy">
          <span class="at-eyebrow">01 / TRIẾT LÝ GIÁM TUYỂN</span>
          <h2 class="at-heading-lg">
            Giữa điêu khắc tĩnh và kỷ luật cơ khí chuyển động.
          </h2>
          <p class="at-lead-body">
            Được thành lập từ niềm tin rằng một chiếc xe thu nhỏ xứng đáng nhận được sự trân trọng
            tương đương nguyên mẫu ngoài đời thực, mọi hiện vật trước khi lên kệ ARES đều trải qua
            quy trình kiểm định ngoại quan và cơ khí 12 bước.
          </p>

          <ul class="at-std-ledger">
            <li v-for="std in STANDARDS" :key="std.code">
              <span class="at-std-num">{{ std.code }}</span>
              <div>
                <b>{{ std.title }}</b>
                <p>{{ std.desc }}</p>
              </div>
            </li>
          </ul>
        </div>

        <div class="at-man-gallery">
          <figure class="at-mosaic-tall">
            <img src="/images/v1/hero-left-clean.jpg" alt="Cụm phanh gốm và la-zăng GT3 RS" loading="lazy" />
            <figcaption>
              <small>PRECISION DETAIL</small>
              <span>Kết cấu phanh gốm &amp; nước sơn đa lớp đạt độ sâu quang học showroom</span>
            </figcaption>
          </figure>
          <div class="at-mosaic-stack">
            <figure class="at-mosaic-card">
              <img src="/images/catalog-v1/ferrari-250gto.jpg" alt="Ferrari 250 GTO Collector Piece" loading="lazy" />
              <figcaption>
                <small>COLLECTOR DIE-CAST</small>
                <span>Di sản Ferrari 250 GTO 1:18</span>
              </figcaption>
            </figure>
            <figure class="at-mosaic-card">
              <img src="/images/journal/collector-shelf.jpg" alt="Không gian tủ trưng bày gỗ sồi" loading="lazy" />
              <figcaption>
                <small>ARCHIVAL STORAGE</small>
                <span>Tủ gỗ sồi chống tia UV &amp; độ ẩm</span>
              </figcaption>
            </figure>
          </div>
        </div>
      </div>
    </section>

    <!-- ================= 3. PAINT-TO-SAMPLE CHROMATIC ATELIER ================= -->
    <section id="bang-mau" class="at-sec at-sec-pts at-reveal">
      <div class="at-pts-ambient" aria-hidden="true" />
      <div class="at-wrap">
        <div class="at-sec-head">
          <div>
            <span class="at-eyebrow" :style="{ color: activePaint.hex }">02 / PHÒNG SƠN BIỂU TƯỢNG · PAINT-TO-SAMPLE</span>
            <h2 class="at-heading-lg">Sáu Sắc Sơn Di Sản Của Thế Giới Tốc Độ</h2>
          </div>
          <p class="at-sec-sub">
            Màu sơn định hình linh hồn mỗi cỗ máy. Chạm vào từng mẫu mã màu OEM bên dưới để chuyển đổi
            ánh sáng phòng trưng bày và xem chi tiết lớp phủ kim loại nguyên bản.
          </p>
        </div>

        <!-- Swatch Selector Strip -->
        <div class="at-pts-rail" role="tablist" aria-label="Bảng màu OEM Paint-to-Sample">
          <button
            v-for="(sw, idx) in PAINT_PALETTE"
            :key="sw.code"
            type="button"
            role="tab"
            :aria-selected="paintIdx === idx"
            :class="['at-pts-tab', { active: paintIdx === idx }]"
            :style="{ '--sw-hex': sw.hex }"
            @click="paintIdx = idx"
          >
            <span class="at-pts-disc" :style="{ background: sw.swatchGrad }" />
            <span class="at-pts-tab-txt">
              <b>{{ sw.short }}</b>
              <small>{{ sw.oemShort }}</small>
            </span>
          </button>
        </div>

        <!-- Main Chromatic Stage -->
        <div class="at-pts-stage-grid">
          <div class="at-pts-visual">
            <div class="at-pts-plinth" aria-hidden="true" />
            <transition name="at-fade" mode="out-in">
              <img :key="activePaint.code" :src="activePaint.img" :alt="activePaint.car" loading="lazy" />
            </transition>
            <div class="at-pts-stamp">
              <i :style="{ background: activePaint.hex }" />
              <span>{{ activePaint.oem }}</span>
            </div>
          </div>

          <div class="at-pts-sheet">
            <span class="at-pts-origin" :style="{ color: activePaint.hex }">
              {{ activePaint.origin }} · {{ activePaint.finish }}
            </span>
            <h3>{{ activePaint.name }}</h3>
            <p class="at-pts-model">Mẫu xe đại diện: <b>{{ activePaint.car }}</b></p>
            <p class="at-pts-desc">{{ activePaint.desc }}</p>

            <div class="at-pts-gloss-meter">
              <div class="at-gloss-top">
                <span>ĐỘ BÓNG QUANG HỌC (MIRROR GLOSS)</span>
                <b>{{ activePaint.gloss }}</b>
              </div>
              <div class="at-gloss-bar">
                <i :style="{ width: `${activePaint.glossPct}%`, background: activePaint.swatchGrad }" />
              </div>
            </div>

            <dl class="at-pts-specs">
              <div>
                <dt>CẤU TRÚC SƠN</dt>
                <dd>{{ activePaint.layers }}</dd>
              </div>
              <div>
                <dt>TỶ LỆ SẴN CÓ</dt>
                <dd>{{ activePaint.scale }}</dd>
              </div>
            </dl>

            <router-link :to="activePaint.to" class="at-pts-action" :style="{ background: activePaint.hex }">
              <span>Xem xe mang sắc {{ activePaint.short }}</span>
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2"><path d="M5 12h14M13 6l6 6-6 6"/></svg>
            </router-link>
          </div>
        </div>
      </div>
    </section>

    <!-- ================= 4. DARKROOM OPTICAL LOUPE 2.5× (OBSIDIAN) ================= -->
    <section id="che-tac" class="at-sec at-sec-dark at-reveal">
      <div class="at-wrap">
        <div class="at-sec-head at-head-dark">
          <div>
            <span class="at-eyebrow at-eyebrow-gold">03 / PHÒNG KIỂM ĐỊNH QUANG HỌC</span>
            <h2 class="at-heading-lg">Giải Phẫu Độ Chính Xác Qua Thấu Kính 2.5×</h2>
          </div>
          <p class="at-sec-sub">
            Di chuyển con trỏ trực tiếp lên ảnh để bật kính lúp soi vân sơn, đường chỉ khâu và lưới thép quang khắc 0.08 mm.
          </p>
        </div>

        <div class="at-lab-toolbar">
          <div class="at-lab-tabs" role="tablist" aria-label="Góc khảo sát Countach">
            <button
              v-for="(sp, si) in SPECIMENS"
              :key="sp.code"
              type="button"
              :class="{ active: specimenIdx === si }"
              @click="selectSpecimen(si)"
            >
              <small>{{ sp.code }}</small> {{ sp.label }}
            </button>
          </div>

          <button
            type="button"
            :class="['at-loupe-switch', { on: loupeEnabled }]"
            @click="loupeEnabled = !loupeEnabled"
          >
            <i /> Kính lúp 2.5×: {{ loupeEnabled ? 'BẬT' : 'TẮT' }}
          </button>
        </div>

        <div class="at-lab-grid">
          <div
            class="at-lab-stage"
            @mousemove="onLoupeMove"
            @mouseenter="loupeHover = true"
            @mouseleave="loupeHover = false"
          >
            <img :src="currentSpecimen.img" :alt="currentSpecimen.title" class="at-lab-img" />

            <button
              v-for="(pin, pi) in currentSpecimen.pins"
              :key="pin.title"
              type="button"
              :style="{ left: `${pin.x}%`, top: `${pin.y}%` }"
              :class="['at-pin', { active: activePinIdx === pi }]"
              :aria-label="pin.title"
              @click.stop="activePinIdx = pi"
            >
              <span>0{{ pi + 1 }}</span>
            </button>

            <div
              v-if="loupeEnabled && loupeHover"
              class="at-loupe-lens"
              :style="loupeStyle"
              aria-hidden="true"
            >
              <span class="at-loupe-reticle" />
              <span class="at-loupe-badge">2.5× OPTICAL</span>
            </div>
          </div>

          <aside class="at-lab-ledger">
            <div class="at-lab-spec-head">
              <small>{{ currentSpecimen.marque }} · {{ currentSpecimen.scale }}</small>
              <h3>{{ currentSpecimen.title }}</h3>
              <p>{{ currentSpecimen.summary }}</p>
            </div>

            <div class="at-lab-callout">
              <span class="at-callout-kicker">ĐIỂM SOI 0{{ activePinIdx + 1 }}</span>
              <h4>{{ currentPin.title }}</h4>
              <p>{{ currentPin.detail }}</p>
              <div class="at-callout-tol">
                <span>Tiêu chuẩn ARES</span>
                <b>{{ currentPin.tolerance }}</b>
              </div>
            </div>

            <div class="at-pin-list">
              <button
                v-for="(pin, pi) in currentSpecimen.pins"
                :key="pin.title"
                type="button"
                :class="{ active: activePinIdx === pi }"
                @click="activePinIdx = pi"
              >
                <small>0{{ pi + 1 }}</small>
                <span>{{ pin.title }}</span>
              </button>
            </div>
          </aside>
        </div>
      </div>
    </section>

    <!-- ================= 5. SPLIT CURTAIN & PROPORTIONAL SCALE HORIZON ================= -->
    <section id="doi-chieu" class="at-sec at-sec-white at-reveal">
      <div class="at-wrap">
        <div class="at-sec-head">
          <div>
            <span class="at-eyebrow">04 / HAI THẾ GIỚI · TĨNH &amp; ĐỘNG</span>
            <h2 class="at-heading-lg">Đối Chiếu Bảo Tàng Tĩnh Và Cơ Khí Tốc Độ</h2>
          </div>
          <div class="at-split-presets">
            <button type="button" :class="{ active: splitPos > 75 }" @click="splitPos = 86">Die-Cast Tĩnh</button>
            <button type="button" :class="{ active: splitPos >= 40 && splitPos <= 60 }" @click="splitPos = 50">50 / 50</button>
            <button type="button" :class="{ active: splitPos < 25 }" @click="splitPos = 14">RC Hiệu Năng</button>
          </div>
        </div>

        <div
          ref="splitRef"
          class="at-curtain"
          @pointerdown="startSplitDrag"
          @pointermove="onSplitDrag"
          @pointerup="stopSplitDrag"
          @pointercancel="stopSplitDrag"
        >
          <div class="at-curtain-layer">
            <img src="/images/catalog-v1/arrma-typhon.jpg" alt="ARRMA Typhon 6S Brushless" loading="lazy" />
            <div class="at-curtain-tag right">
              <small>DYNAMIC PERFORMANCE · RC 1:8</small>
              <b>ARRMA Typhon 6S BLX</b>
              <span>112 km/h · Motor 2050KV · Giảm xóc nhôm CNC</span>
            </div>
          </div>

          <div
            class="at-curtain-layer"
            :style="{ clipPath: `inset(0 ${100 - splitPos}% 0 0)` }"
          >
            <img src="/images/catalog-v1/auction-f40-gold.jpg" alt="Ferrari F40 Gold Collector 1:18" loading="lazy" />
            <div class="at-curtain-tag left">
              <small>STATIC ARTWORK · DIE-CAST 1:18</small>
              <b>Ferrari F40 Gold Edition</b>
              <span>Phiên bản giới hạn · Nước sơn mạ Champagne Gold</span>
            </div>
          </div>

          <div class="at-curtain-handle" :style="{ left: `${splitPos}%` }">
            <div class="at-handle-knob" aria-hidden="true">⇄</div>
          </div>
        </div>

        <!-- Continuous Architectural Proportion Horizon -->
        <div id="ty-le" class="at-scale-horizon">
          <div class="at-horizon-head">
            <div>
              <span class="at-eyebrow">04B / HỆ QUY CHIẾU TỶ LỆ (1:8 → 1:64)</span>
              <h3>So Sánh Kích Thước Thực Tế Trên Thước Đo Milimet</h3>
            </div>
            <span class="at-horizon-hint">Chạm từng tỷ lệ trên bản vẽ để xem thông số &amp; khuyến nghị trưng bày</span>
          </div>

          <div class="at-horizon-board">
            <div class="at-ruler-lineup">
              <button
                v-for="(sc, sci) in SCALE_SPECS"
                :key="sc.ratio"
                type="button"
                :class="['at-ruler-car', { active: scaleIdx === sci }]"
                @click="scaleIdx = sci"
              >
                <span class="at-rcar-dim">{{ sc.mm }} mm</span>
                <div class="at-rcar-svg-wrap" :style="{ width: `${sc.barPx}px` }">
                  <svg viewBox="0 0 220 68" fill="none" aria-hidden="true">
                    <path
                      d="M16 46 L26 46 C31 32 45 20 68 18 L122 16 C146 16 168 25 186 35 L204 38 C209 39 211 43 209 47 L194 47"
                      stroke="currentColor"
                      stroke-width="2"
                      stroke-linecap="round"
                    />
                    <circle cx="56" cy="48" r="11" stroke="currentColor" stroke-width="2" />
                    <circle cx="164" cy="48" r="11" stroke="currentColor" stroke-width="2" />
                    <line x1="68" y1="48" x2="152" y2="48" stroke="currentColor" stroke-width="1.6" />
                  </svg>
                </div>
                <span class="at-rcar-ratio">{{ sc.ratio }}</span>
              </button>
            </div>

            <div class="at-horizon-detail">
              <div class="at-hd-img">
                <img :src="currentScale.img" :alt="`Mô hình tỷ lệ ${currentScale.ratio}`" loading="lazy" />
              </div>
              <div class="at-hd-copy">
                <div class="at-hd-top">
                  <span class="at-hd-badge">TỶ LỆ {{ currentScale.ratio }}</span>
                  <small>CHIỀU DÀI TIÊU CHUẨN {{ currentScale.mm }} MM</small>
                </div>
                <p>{{ currentScale.usage }}</p>
                <dl class="at-hd-specs">
                  <div>
                    <dt>MẬT ĐỘ LINH KIỆN</dt>
                    <dd>{{ currentScale.parts }}</dd>
                  </div>
                  <div>
                    <dt>TRỌNG LƯỢNG TỊNH</dt>
                    <dd>{{ currentScale.weight }}</dd>
                  </div>
                </dl>
                <router-link :to="currentScale.link" class="at-text-cta">
                  Khám phá danh mục tỷ lệ {{ currentScale.ratio }} →
                </router-link>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ================= 6. EDITORIAL PHOTO BENTO: 6 PILLARS (WARM STONE) ================= -->
    <section id="he-sinh-thai" class="at-sec at-sec-stone at-reveal">
      <div class="at-wrap">
        <div class="at-sec-head">
          <div>
            <span class="at-eyebrow">05 / HỆ SINH THÁI TOÀN DIỆN</span>
            <h2 class="at-heading-lg">Sáu Không Gian Chuyên Biệt Tại ARES</h2>
          </div>
          <p class="at-sec-sub">
            Từ sàn đấu giá giới hạn, xưởng kỹ thuật RC đến phòng thiết kế tủ kính và tạp chí chuyên ngành — mọi trải nghiệm được kết nối liền mạch.
          </p>
        </div>

        <div class="at-bento-grid">
          <router-link
            v-for="(item, idx) in PILLARS"
            :key="item.num"
            :to="item.to"
            :class="['at-bento-tile', idx === 0 ? 'wide-7' : idx === 1 ? 'wide-5' : idx < 5 ? 'col-4' : 'wide-12']"
          >
            <img :src="item.img" :alt="item.title" loading="lazy" />
            <div class="at-bento-scrim" aria-hidden="true" />
            <div class="at-bento-content">
              <div class="at-bento-top">
                <span class="at-bento-num">{{ item.num }}</span>
                <span class="at-bento-tag">{{ item.tag }}</span>
              </div>
              <div class="at-bento-bottom">
                <h3>{{ item.title }}</h3>
                <p>{{ item.desc }}</p>
                <span class="at-bento-cta">{{ item.cta }} ↗</span>
              </div>
            </div>
          </router-link>
        </div>
      </div>
    </section>

    <!-- ================= 7. MARQUE DIRECTORY & HERITAGE CHRONICLE ================= -->
    <section id="dau-moc" class="at-sec at-sec-white at-reveal">
      <div class="at-wrap">
        <div class="at-sec-head">
          <div>
            <span class="at-eyebrow">06 / ĐỐI TÁC QUỐC TẾ &amp; DÒNG THỜI GIAN</span>
            <h2 class="at-heading-lg">{{ liveBrandCount }}+ Thương Hiệu Danh Tiếng Được Giám Tuyển</h2>
          </div>
          <div class="at-brand-filters">
            <button
              v-for="f in BRAND_FILTERS"
              :key="f.key"
              type="button"
              :class="{ active: brandFilter === f.key }"
              @click="brandFilter = f.key"
            >
              {{ f.label }}
            </button>
          </div>
        </div>

        <!-- Compact Engraved Marque Ledger (Zero hollow white cards!) -->
        <div class="at-marque-grid">
          <router-link
            v-for="b in filteredBrands"
            :key="b.slug"
            :to="{ path: '/products', query: { q: b.name } }"
            class="at-marque-row"
          >
            <img :src="`/images/brands/${b.slug}.svg`" :alt="b.name" loading="lazy" />
            <div class="at-mq-info">
              <b>{{ b.name }}</b>
              <small>{{ b.origin }} · {{ b.specialty }}</small>
            </div>
            <span class="at-mq-arrow" aria-hidden="true">↗</span>
          </router-link>
          <router-link
            v-if="brandFilter === 'all'"
            to="/products"
            class="at-marque-row at-marque-all"
          >
            <span class="at-mq-plus">+{{ Math.max(3, liveBrandCount - BRANDS.length) }}</span>
            <div class="at-mq-info">
              <b>Toàn bộ Kho Hiện vật</b>
              <small>Xem toàn bộ {{ liveProductCount }}+ sản phẩm chính hãng</small>
            </div>
            <span class="at-mq-arrow" aria-hidden="true">↗</span>
          </router-link>
        </div>

        <!-- Heritage Chronicle -->
        <div class="at-chronicle-block">
          <div class="at-chr-bar">
            <span class="at-eyebrow" style="margin:0">BIÊN NIÊN SỬ PHÁT TRIỂN (2019 — 2026)</span>
            <div class="at-year-tabs">
              <button
                v-for="(ms, mi) in CHRONICLE"
                :key="ms.year"
                type="button"
                :class="{ active: activeYear === mi }"
                @click="activeYear = mi"
              >
                {{ ms.year }}
              </button>
            </div>
          </div>

          <div class="at-chr-spread">
            <div class="at-chr-numeral">{{ CHRONICLE[activeYear].year }}</div>
            <div class="at-chr-body">
              <h3>{{ CHRONICLE[activeYear].title }}</h3>
              <p>{{ CHRONICLE[activeYear].body }}</p>
              <div class="at-chr-chips">
                <span v-for="f in CHRONICLE[activeYear].facts" :key="f">{{ f }}</span>
              </div>
            </div>
            <div class="at-chr-photo">
              <img :src="CHRONICLE[activeYear].img" :alt="CHRONICLE[activeYear].title" loading="lazy" />
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ================= 8. SHOWROOM CONCIERGE & GOVERNANCE (#terms, #privacy) ================= -->
    <section id="cam-ket" class="at-sec at-sec-stone at-reveal">
      <div class="at-wrap">
        <div class="at-concierge-hero">
          <img src="/images/v1/hero-right-clean.jpg" alt="Showroom & Xưởng Dịch Vụ ARES" loading="lazy" />
          <div class="at-concierge-scrim" aria-hidden="true" />
          <div class="at-concierge-inner">
            <span class="at-eyebrow at-eyebrow-gold">07 / SHOWROOM &amp; ĐƯỜNG THỬ THỰC NGHIỆM</span>
            <h2>Trải Nghiệm Trực Tiếp Tại Showroom ARES</h2>
            <p>
              Cầm trên tay những phiên bản giới hạn, kiểm tra nước sơn dưới ánh sáng chuẩn bảo tàng
              hoặc đặt lịch cân chỉnh xe RC cùng kỹ thuật viên trưởng tại tổ hợp 300 m².
            </p>
            <dl class="at-visit-strip">
              <div>
                <dt>GIỜ MỞ CỬA</dt>
                <dd>08:00 – 21:00 (Thứ Hai – Chủ Nhật)</dd>
              </div>
              <div>
                <dt>ĐƯỜNG DÂY NÓNG</dt>
                <dd>{{ HOTLINE }}</dd>
              </div>
              <div>
                <dt>QUY MÔ TRƯNG BÀY</dt>
                <dd>300 m² Showroom &amp; Sân thử RC</dd>
              </div>
            </dl>
            <div class="at-concierge-actions">
              <router-link to="/products" class="at-btn-primary">Xem Bộ Sưu Tập Hiện Có</router-link>
              <router-link to="/workshop" class="at-btn-outline-light">Đặt Lịch Xưởng Dịch Vụ RC</router-link>
            </div>
          </div>
        </div>

        <div class="at-gov-ledger">
          <section id="terms" class="at-gov-col">
            <span class="at-eyebrow">QUY CHUẨN GIAO DỊCH</span>
            <h3>Điều khoản dịch vụ &amp; Bảo chứng chính hãng</h3>
            <p>
              Mọi giá niêm yết tại ARES đều đã bao gồm thuế GTGT (VAT) và đi kèm cam kết nguồn gốc chính hãng 100%.
              Khách hàng được hỗ trợ đổi trả trong vòng <b>07 ngày</b> đối với sản phẩm còn nguyên tem niêm phong, hộp tiêu chuẩn và phụ kiện đi kèm.
              Chính sách ưu đãi không áp dụng cộng dồn nhiều mã giảm giá; điểm tích luỹ thành viên dùng thanh toán tối đa <b>50% giá trị đơn hàng</b>.
              Đối với các phiên đấu giá hiện vật hiếm, người thắng đấu giá cần hoàn tất thanh toán trong vòng <b>48 giờ</b> để xác lập Chứng nhận điện tử E-Certificate.
            </p>
          </section>

          <section id="privacy" class="at-gov-col">
            <span class="at-eyebrow">BẢO MẬT THÔNG TIN</span>
            <h3>Chính sách quyền riêng tư của Nhà sưu tầm</h3>
            <p>
              Hồ sơ cá nhân, lịch sử sưu tầm trên Garage số, số điện thoại, địa chỉ email và thông tin giao nhận của Quý khách được bảo mật nghiêm ngặt.
              Dữ liệu chỉ được sử dụng cho mục đích thực hiện đơn hàng, kích hoạt bảo hành điện tử, chăm sóc hậu mãi định kỳ và chuyển giao tối thiểu
              cho đối tác vận chuyển / cổng thanh toán được cấp phép để hoàn tất giao dịch.
            </p>
          </section>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import api from '../api'
import { HOTLINE } from '../format'

// ==================== HERO SPOTLIGHT & FEATURED PLATES ====================
const pageRef = ref(null)
const heroLight = reactive({ x: 64, y: 40 })
const heroParallax = reactive({ x: 0, y: 0 })

function onHeroMove(e) {
  const rect = e.currentTarget.getBoundingClientRect()
  const px = ((e.clientX - rect.left) / rect.width) * 100
  const py = ((e.clientY - rect.top) / rect.height) * 100
  heroLight.x = px
  heroLight.y = py
  heroParallax.x = ((px - 50) / 50) * -9
  heroParallax.y = ((py - 50) / 50) * -7
}

function resetHeroLight() {
  heroLight.x = 64
  heroLight.y = 40
  heroParallax.x = 0
  heroParallax.y = 0
}

const HERO_PLATES = [
  {
    code: '01',
    kicker: 'COLLECTOR ARCHIVE',
    name: 'Lamborghini Countach LP5000 QV',
    scale: '1:18 DIE-CAST',
    img: '/images/catalog-v1/auction-countach-main.jpg'
  },
  {
    code: '02',
    kicker: 'CONCOURS LIMITED',
    name: 'Ferrari F40 Oro Elios Gold',
    scale: '1:18 LIMITED',
    img: '/images/catalog-v1/auction-f40-gold.jpg'
  },
  {
    code: '03',
    kicker: 'BRUSHLESS PERFORMANCE',
    name: 'ARRMA Typhon 6S BLX Buggy',
    scale: '1:8 RC 112 KM/H',
    img: '/images/catalog-v1/arrma-typhon.jpg'
  }
]
const heroPlateIdx = ref(0)

const liveProductCount = ref(57)
const liveBrandCount = ref(17)

const heroMetrics = computed(() => [
  { label: 'MẪU XE TUYỂN CHỌN', value: `${liveProductCount.value}+`, note: 'Die-Cast, RC & phụ kiện sẵn kho' },
  { label: 'ĐỐI TÁC QUỐC TẾ', value: `${liveBrandCount.value}`, note: 'Thương hiệu bản quyền chính hãng' },
  { label: 'KHÔNG GIAN SHOWROOM', value: '300 m²', note: 'Phòng trưng bày & sân thử thực tế' },
  { label: 'SAI SỐ ĐỐI CHIẾU CAD', value: '±0.08 mm', note: 'Quy chuẩn kiểm định ngoại quan 12 bước' }
])

// ==================== STICKY INDEX RAIL (FITS CLEANLY WITHOUT CLIPPING) ====================
const CHAPTERS = [
  { id: 'triet-ly', num: '01', label: 'Triết lý' },
  { id: 'bang-mau', num: '02', label: 'Bảng màu OEM' },
  { id: 'che-tac', num: '03', label: 'Soi 2.5×' },
  { id: 'doi-chieu', num: '04', label: 'Tĩnh & Động' },
  { id: 'he-sinh-thai', num: '05', label: 'Hệ sinh thái' },
  { id: 'dau-moc', num: '06', label: 'Đối tác & Showroom' }
]
const activeChapter = ref('triet-ly')
const scrollProgress = ref(0)

function handleScroll() {
  const doc = document.documentElement
  const maxScroll = Math.max(1, doc.scrollHeight - window.innerHeight)
  scrollProgress.value = Math.min(1, Math.max(0, window.scrollY / maxScroll))

  for (let i = CHAPTERS.length - 1; i >= 0; i--) {
    const el = document.getElementById(CHAPTERS[i].id)
    if (el && el.getBoundingClientRect().top <= 165) {
      activeChapter.value = CHAPTERS[i].id
      break
    }
  }
}

const STANDARDS = [
  { code: '01', title: 'Sơn Đa Lớp Chuẩn Nhà Máy', desc: 'Áp dụng đúng mã sơn OEM của Ferrari, Lamborghini, Nissan và Porsche.' },
  { code: '02', title: 'Độ Khít Thân Vỏ ≤ 0.12 mm', desc: 'Cửa cắt kéo, capo và kính lái cân chỉnh chính xác trên từng bản đúc.' },
  { code: '03', title: 'Chứng Nhận Nguồn Gốc E-Cert', desc: 'Mỗi phiên bản hiếm đi kèm mã định danh điện tử lưu trữ lịch sử sở hữu.' }
]

// ==================== PAINT-TO-SAMPLE (PTS) OEM FINISHES ====================
const PAINT_PALETTE = [
  {
    code: 'rosso',
    short: 'Rosso Corsa',
    oemShort: 'FER-322',
    name: 'Rosso Corsa 322 — Đỏ Huyền Thoại Maranello',
    oem: 'FER-322 · SCUDERIA MARANELLO',
    origin: 'MARANELLO CLASSIC',
    finish: 'Solid Concours Lacquer',
    car: 'Ferrari 250 GTO & F40 Classic',
    desc: 'Sắc đỏ chuẩn mực của lịch sử đua xe Ý suốt bảy thập kỷ, tạo độ tương phản uy quyền khi trưng bày trong tủ gỗ sồi tự nhiên.',
    layers: 'Sơn mài 4 lớp đánh bóng tay',
    gloss: '95.5 GU',
    glossPct: 92,
    scale: '1:18 & 1:43 Die-Cast',
    hex: '#9f1239',
    glow: 'rgba(159, 18, 57, 0.16)',
    soft: 'rgba(159, 18, 57, 0.08)',
    swatchGrad: 'linear-gradient(135deg, #fb7185 0%, #be123c 55%, #881337 100%)',
    img: '/images/catalog-v1/bburago-f40.jpg',
    to: '/products'
  },
  {
    code: 'arancio',
    short: 'Arancio Borealis',
    oemShort: 'LAM-L0E2',
    name: 'Arancio Borealis — Cam Ánh Kim Ba Lớp',
    oem: 'LAM-L0E2 · SANT’AGATA',
    origin: 'ITALIAN SUPERCAR FINISH',
    finish: '3-Coat Pearl Metallic',
    car: 'Lamborghini Aventador SVJ 1:18',
    desc: 'Sắc cam ngọc trai rực rỡ dưới ánh đèn studio, làm nổi bật từng đường gân xẻ gió khí động học đặc trưng của Lamborghini.',
    layers: '4 lớp (Primer + Base + Pearl + 2K Clear)',
    gloss: '96.4 GU',
    glossPct: 94,
    scale: '1:18 & 1:24 Collector',
    hex: '#c2410c',
    glow: 'rgba(234, 88, 12, 0.16)',
    soft: 'rgba(234, 88, 12, 0.08)',
    swatchGrad: 'linear-gradient(135deg, #fdba74 0%, #ea580c 55%, #9a3412 100%)',
    img: '/images/catalog-v1/aventador-orange.jpg',
    to: '/products'
  },
  {
    code: 'verde',
    short: 'Verde Mantis',
    oemShort: 'LAM-L599',
    name: 'Verde Mantis — Xanh Ngọc Lục Bảo Đua GT',
    oem: 'LAM-L599 · GT3 RACING',
    origin: 'MOTORSPORT HERITAGE',
    finish: 'Metallic Chroma Green',
    car: 'Lamborghini Huracán Performante',
    desc: 'Tông xanh lá hiệu năng cao biểu tượng của đội đua GT3, phản chiếu ánh kim sắc lạnh trên thân xe carbon siêu nhẹ.',
    layers: '3 lớp tĩnh điện vi hạt',
    gloss: '94.8 GU',
    glossPct: 89,
    scale: '1:18 · 1:24 · 1:64',
    hex: '#15803d',
    glow: 'rgba(21, 128, 61, 0.16)',
    soft: 'rgba(21, 128, 61, 0.08)',
    swatchGrad: 'linear-gradient(135deg, #86efac 0%, #16a34a 55%, #14532d 100%)',
    img: '/images/catalog-v1/huracan-green.jpg',
    to: '/products'
  },
  {
    code: 'bayside',
    short: 'Bayside Blue',
    oemShort: 'NIS-TV2',
    name: 'Bayside Blue TV2 — Xanh Đại Dương JDM',
    oem: 'NIS-TV2 · SKYLINE BNR34',
    origin: 'JAPANESE JDM ICON',
    finish: 'Deep Metallic Sapphire',
    car: 'Nissan Skyline GT-R (R34)',
    desc: 'Màu xanh huyền thoại gắn liền kỷ nguyên vàng JDM Nhật Bản, tái hiện chuẩn xác hạt nhũ lam sâu trên thân đúc nguyên khối.',
    layers: '3 lớp nhũ kim loại siêu mịn',
    gloss: '95.2 GU',
    glossPct: 91,
    scale: '1:18 & 1:64 Premium',
    hex: '#0369a1',
    glow: 'rgba(3, 105, 161, 0.16)',
    soft: 'rgba(3, 105, 161, 0.08)',
    swatchGrad: 'linear-gradient(135deg, #7dd3fc 0%, #0284c7 55%, #0c4a6e 100%)',
    img: '/images/catalog-v1/hw-r34.jpg',
    to: '/collections'
  },
  {
    code: 'viola',
    short: 'Viola Parsifae',
    oemShort: 'PTS-V08',
    name: 'Viola Parsifae — Tím Hoàng Gia Ánh Nhũ',
    oem: 'PTS-V08 · BESPOKE PROGRAM',
    origin: 'TAILOR-MADE ATELIER',
    finish: 'Deep Pearl Violet',
    car: 'Lamborghini Aventador Bespoke',
    desc: 'Tông tím cá nhân hóa hiếm gặp nhất của giới sưu tầm hiện đại, chuyển mượt giữa sắc tím trầm và ánh lam ngọc trai.',
    layers: '4 lớp phủ bóng UV-Shield',
    gloss: '97.0 GU',
    glossPct: 96,
    scale: '1:18 Limited Run',
    hex: '#6d28d9',
    glow: 'rgba(109, 40, 217, 0.15)',
    soft: 'rgba(109, 40, 217, 0.08)',
    swatchGrad: 'linear-gradient(135deg, #c4b5fd 0%, #7c3aed 55%, #4c1d95 100%)',
    img: '/images/catalog-v1/aventador-purple.jpg',
    to: '/products'
  },
  {
    code: 'oro',
    short: 'Oro Elios Gold',
    oemShort: 'AUC-24K',
    name: 'Oro Elios — Vàng Kim Đấu Giá Độc Bản',
    oem: 'AUC-24K · CONCOURS LIMITED',
    origin: 'AUCTION EXCLUSIVE',
    finish: 'Electroplated Champagne Gold',
    car: 'Ferrari F40 Gold Collector Edition',
    desc: 'Phiên bản mạ vàng Champagne giới hạn dành riêng cho sàn Đấu Giá ARES kèm chứng nhận nguồn gốc E-Certificate định danh.',
    layers: 'Phủ kim loại gương phản xạ cao',
    gloss: '98.5 GU',
    glossPct: 99,
    scale: '1:18 Collector Vault',
    hex: '#a16207',
    glow: 'rgba(200, 157, 84, 0.22)',
    soft: 'rgba(161, 98, 7, 0.09)',
    swatchGrad: 'linear-gradient(135deg, #fde68a 0%, #d97706 55%, #78350f 100%)',
    img: '/images/catalog-v1/auction-f40-gold.jpg',
    to: '/auctions'
  }
]
const paintIdx = ref(0)
const activePaint = computed(() => PAINT_PALETTE[paintIdx.value])

// ==================== OPTICAL LOUPE SPECIMENS ====================
const SPECIMENS = [
  {
    code: '01',
    label: 'Ngoại thất Bertone',
    marque: 'LAMBORGHINI COUNTACH LP5000 QV',
    scale: '1:18 DIE-CAST',
    title: 'Thân Vỏ Hình Nêm & Sơn Trắng Ngọc Trai',
    summary: 'Đúc kim loại áp lực cao kết hợp 4 lớp sơn tĩnh điện và đánh bóng thủ công từng mảng góc cạnh.',
    img: '/images/catalog-v1/auction-countach-main.jpg',
    pins: [
      {
        x: 27,
        y: 56,
        title: 'Cụm đèn pha Pop-up & Mũi cắt gió',
        detail: 'Nắp đèn ẩn khớp khít với mặt phẳng capo trước theo đúng góc vát nguyên bản của Marcello Gandini.',
        tolerance: 'Khe hở ≤ 0.12 mm'
      },
      {
        x: 52,
        y: 41,
        title: 'Cơ cấu cửa cắt kéo Scissor Doors',
        detail: 'Bản lề lò xo hợp kim giữ cửa nâng thẳng đứng chắc chắn, viền cao su sơn mờ tách lớp sắc sảo.',
        tolerance: 'Chịu mỏi 5.000 chu kỳ đóng mở'
      },
      {
        x: 75,
        y: 49,
        title: 'Hốc hút gió làm mát V12 đặt giữa',
        detail: 'Lưới tản nhiệt quang khắc xuyên thấu bằng thép không gỉ thay cho nhựa đúc đặc thông thường.',
        tolerance: 'Độ dày lưới thép 0.08 mm'
      }
    ]
  },
  {
    code: '02',
    label: 'Khoang động cơ V12',
    marque: 'QUATTROVALVOLE 5.2L ENGINE BAY',
    scale: 'MECHANICAL STUDY',
    title: 'Sáu Bộ Chế Hòa Khí Weber & Dây Đánh Lửa',
    summary: 'Mở nắp khoang máy hé lộ khối động cơ V12 đặt dọc với đầy đủ thanh giằng và ống dẫn nhiên liệu.',
    img: '/images/catalog-v1/auction-countach-engine.jpg',
    pins: [
      {
        x: 48,
        y: 46,
        title: 'Nắp quy-lát sơn nhăn Quattrovalvole',
        detail: 'Bề mặt sơn nhăn đen (wrinkle black) đặc trưng thập niên 1980 cùng chữ khắc laser sắc nét.',
        tolerance: 'Chuẩn bản vẽ xưởng Sant’Agata'
      },
      {
        x: 64,
        y: 58,
        title: 'Hệ thống dây dẫn & Khung ống phụ',
        detail: 'Từng sợi dây cao áp micro-wire được luồn thủ công đúng thứ tự xi-lanh.',
        tolerance: '140+ chi tiết riêng khoang máy'
      }
    ]
  },
  {
    code: '03',
    label: 'Khoang lái Thủ công',
    marque: 'COCKPIT & INSTRUMENTATION',
    scale: 'BORDEAUX LEATHER',
    title: 'Cần Số Rãnh Kim Loại & Đồng Hồ Jaeger',
    summary: 'Tương phản kinh điển giữa ngoại thất trắng Bianco và nội thất da đỏ trầm khâu múi.',
    img: '/images/catalog-v1/auction-countach-interior.jpg',
    pins: [
      {
        x: 42,
        y: 48,
        title: 'Vô-lăng 3 chấu & Cụm đồng hồ cơ học',
        detail: 'Kim chỉ tốc độ in độ phân giải cao dưới mặt kính trong suốt, liên động trực tiếp bánh trước.',
        tolerance: 'In tampon 1.200 DPI'
      },
      {
        x: 62,
        y: 64,
        title: 'Cần số rãnh H-Pattern (Gated Shifter)',
        detail: 'Rãnh sang số 5 cấp phay kim loại sáng bóng — điểm nhận diện biểu tượng của dòng xe sưu tầm.',
        tolerance: 'Phay quang khắc nguyên tấm'
      }
    ]
  }
]

const specimenIdx = ref(0)
const activePinIdx = ref(0)
const loupeEnabled = ref(true)
const loupeHover = ref(false)
const loupePos = reactive({ x: 50, y: 50, px: 0, py: 0 })

const currentSpecimen = computed(() => SPECIMENS[specimenIdx.value])
const currentPin = computed(() => currentSpecimen.value.pins[activePinIdx.value] || currentSpecimen.value.pins[0])

function selectSpecimen(idx) {
  specimenIdx.value = idx
  activePinIdx.value = 0
}

function onLoupeMove(e) {
  const rect = e.currentTarget.getBoundingClientRect()
  loupePos.px = e.clientX - rect.left
  loupePos.py = e.clientY - rect.top
  loupePos.x = Math.min(100, Math.max(0, (loupePos.px / rect.width) * 100))
  loupePos.y = Math.min(100, Math.max(0, (loupePos.py / rect.height) * 100))
}

const loupeStyle = computed(() => ({
  left: `${loupePos.px - 92}px`,
  top: `${loupePos.py - 92}px`,
  backgroundImage: `url(${currentSpecimen.value.img})`,
  backgroundSize: '250%',
  backgroundPosition: `${loupePos.x}% ${loupePos.y}%`
}))

// ==================== SPLIT CURTAIN SLIDER ====================
const splitRef = ref(null)
const splitPos = ref(50)
let draggingSplit = false

function updateSplitFromEvent(e) {
  const el = splitRef.value
  if (!el) return
  const rect = el.getBoundingClientRect()
  const pct = ((e.clientX - rect.left) / rect.width) * 100
  splitPos.value = Math.min(92, Math.max(8, pct))
}

function startSplitDrag(e) {
  draggingSplit = true
  e.currentTarget.setPointerCapture?.(e.pointerId)
  updateSplitFromEvent(e)
}
function onSplitDrag(e) {
  if (!draggingSplit) return
  updateSplitFromEvent(e)
}
function stopSplitDrag() {
  draggingSplit = false
}

// ==================== PROPORTIONAL SCALE HORIZON ====================
const SCALE_SPECS = [
  {
    ratio: '1:8',
    mm: 580,
    barPx: 230,
    parts: '950 – 1.800+ chi tiết',
    weight: '4.200 – 6.800 g',
    img: '/images/catalog-v1/lego-911.jpg',
    link: '/products',
    usage: 'Kích thước đại sảnh & Buggy RC 6S công suất lớn. Quan sát trọn vẹn hộp số nhiều cấp, vi sai và hệ thống treo độc lập.'
  },
  {
    ratio: '1:10',
    mm: 450,
    barPx: 184,
    parts: '320 – 650 chi tiết',
    weight: '1.650 – 2.900 g',
    img: '/images/catalog-v1/hpi-rs4.jpg',
    link: '/products?type=RC',
    usage: 'Chuẩn thi đấu quốc tế cho xe RC Touring, Drift và Crawler. Khả năng tinh chỉnh motor, ESC, servo và độ chụm không giới hạn.'
  },
  {
    ratio: '1:18',
    mm: 260,
    barPx: 146,
    parts: '220 – 480 chi tiết',
    weight: '850 – 1.350 g',
    img: '/images/catalog-v1/aventador-orange.jpg',
    link: '/products?type=DISPLAY',
    usage: 'Tỷ lệ vàng kinh điển của nhà sưu tầm Die-Cast: mở toàn bộ cửa, capo trước/sau, thảm nỉ khoang máy và vô-lăng liên động.'
  },
  {
    ratio: '1:24',
    mm: 190,
    barPx: 118,
    parts: '110 – 180 chi tiết',
    weight: '380 – 560 g',
    img: '/images/catalog-v1/huracan-green.jpg',
    link: '/products',
    usage: 'Kích thước cân đối cho bàn làm việc giám đốc và các bộ Model Kit tự lắp ráp, sơn airbrush theo sở thích.'
  },
  {
    ratio: '1:43',
    mm: 110,
    barPx: 92,
    parts: '65 – 95 chi tiết',
    weight: '140 – 210 g',
    img: '/images/catalog-v1/mercedes-300sl.jpg',
    link: '/products',
    usage: 'Chuẩn lưu trữ lịch sử F1 & Le Mans châu Âu, đi kèm đế khắc tên và hộp Acrylic chống bụi tiêu chuẩn.'
  },
  {
    ratio: '1:64',
    mm: 75,
    barPx: 74,
    parts: '28 – 45 chi tiết',
    weight: '45 – 70 g',
    img: '/images/catalog-v1/hw-r34.jpg',
    link: '/collections',
    usage: 'Gọn gàng nhưng sắc sảo với thân gầm kim loại và lốp cao su Real Riders — lý tưởng quy hoạch tủ treo 40–100 mẫu.'
  }
]
const scaleIdx = ref(2)
const currentScale = computed(() => SCALE_SPECS[scaleIdx.value])

// ==================== 6 VISUAL BENTO PILLARS ====================
const PILLARS = [
  {
    num: '01',
    title: 'Sàn Đấu Giá Hiện Vật Giới Hạn',
    tag: 'LIVE AUCTION HOUSE',
    desc: 'Đấu giá thời gian thực các mẫu xe ngừng sản xuất kèm chứng thư định danh E-Certificate.',
    cta: 'Vào Sàn Đấu Giá',
    to: '/auctions',
    img: '/images/catalog-v1/auction-f40-gold.jpg'
  },
  {
    num: '02',
    title: 'Xưởng Kỹ Thuật & Sân Thử 300 m²',
    tag: 'WORKSHOP & TRACK',
    desc: 'Cân chỉnh thước lái, bảo dưỡng vi sai dầu và chạy thử xe RC cùng kỹ thuật viên trưởng.',
    cta: 'Đặt lịch Xưởng',
    to: '/workshop',
    img: '/images/catalog-v1/crawler-orange.jpg'
  },
  {
    num: '03',
    title: 'Cấu Hình Khung Gầm RC',
    tag: 'RC BUILDER',
    desc: 'Kiểm tra tương thích tự động motor Brushless, ESC, pin LiPo và tay khiển.',
    cta: 'Mở Trình Cấu Hình',
    to: '/rc-builder',
    img: '/images/catalog-v1/slash-chassis.jpg'
  },
  {
    num: '04',
    title: 'Thiết Kế Kệ Trưng Bày',
    tag: 'SHELF STUDIO',
    desc: 'Sắp xếp thử bộ sưu tập lên tủ gỗ sồi và khung kính trước khi bài trí.',
    cta: 'Thiết kế Kệ Ảo',
    to: '/shelf-studio',
    img: '/images/catalog-v1/case-oak40.jpg'
  },
  {
    num: '05',
    title: 'Sàn Ký Gửi & Định Giá',
    tag: 'CONSIGNMENT',
    desc: 'Chuyển nhượng và trao đổi mô hình chính hãng qua quy trình kiểm định ARES.',
    cta: 'Xem Sàn Ký Gửi',
    to: '/trade',
    img: '/images/journal/model-care.jpg'
  },
  {
    num: '06',
    title: 'Ấn Phẩm Báo ARES & Hồ Sơ Garage Định Danh',
    tag: 'JOURNAL & DIGITAL ARCHIVE',
    desc: 'Chuyên trang biên tập chiều sâu về lịch sử huyền thoại tốc độ kết hợp Garage lưu giữ danh mục sở hữu và giá trị bộ sưu tập.',
    cta: 'Đọc Báo ARES',
    to: '/journal',
    img: '/images/journal/cobra-story.jpg'
  }
]

// ==================== MARQUE DIRECTORY & CHRONICLE ====================
const BRANDS = [
  { slug: 'kyosho', name: 'Kyosho', origin: 'Nhật Bản · 1963', specialty: 'Die-Cast & Mini-Z', cat: 'diecast' },
  { slug: 'tamiya', name: 'Tamiya', origin: 'Shizuoka · 1946', specialty: 'Model Kit & RC Touring', cat: 'rc' },
  { slug: 'minichamps', name: 'Minichamps', origin: 'Đức · 1990', specialty: 'F1 & Classic Die-Cast', cat: 'diecast' },
  { slug: 'norev', name: 'Norev', origin: 'Pháp · 1946', specialty: 'European Classics 1:18', cat: 'diecast' },
  { slug: 'mini-gt', name: 'MINI GT', origin: 'Hồng Kông', specialty: '1:64 Precision Die-Cast', cat: 'diecast' },
  { slug: 'lego-technic', name: 'LEGO Technic', origin: 'Đan Mạch', specialty: 'Mechanical Supercars', cat: 'diecast' },
  { slug: 'traxxas', name: 'Traxxas', origin: 'Mỹ · 1986', specialty: 'High-Speed Brushless RC', cat: 'rc' },
  { slug: 'futaba', name: 'Futaba', origin: 'Nhật Bản · 1948', specialty: 'Telemetry Radio Systems', cat: 'tech' },
  { slug: 'hot-wheels', name: 'Hot Wheels', origin: 'Mỹ · 1968', specialty: 'RLC & Car Culture 1:64', cat: 'diecast' },
  { slug: 'tomica', name: 'Tomica', origin: 'Nhật Bản · 1970', specialty: 'Tomica Limited Vintage', cat: 'diecast' },
  { slug: 'maisto', name: 'Maisto', origin: 'Quốc tế', specialty: '1:18 & 1:24 Collector', cat: 'diecast' },
  { slug: 'bburago', name: 'Bburago', origin: 'Ý · 1974', specialty: 'Ferrari Licensed 1:18', cat: 'diecast' },
  { slug: 'flysky', name: 'FlySky', origin: 'Quốc tế', specialty: '2.4GHz RC Transmitters', cat: 'tech' },
  { slug: 'skyrc', name: 'SkyRC', origin: 'Quốc tế', specialty: 'Smart Balance Chargers', cat: 'tech' },
  { slug: 'gens-ace', name: 'Gens Ace', origin: 'Đức / Châu Á', specialty: 'High-Discharge LiPo Packs', cat: 'tech' },
  { slug: 'wltoys', name: 'WLtoys', origin: 'Quốc tế', specialty: 'Entry Performance Buggy', cat: 'rc' },
  { slug: 'ares-parts', name: 'ARES Bespoke', origin: 'Việt Nam', specialty: 'Tủ gỗ sồi & Phụ kiện trưng bày', cat: 'tech' }
]
const BRAND_FILTERS = [
  { key: 'all', label: 'Tất cả 17 Hãng' },
  { key: 'diecast', label: 'Mô hình Tĩnh' },
  { key: 'rc', label: 'Xe RC Hiệu năng' },
  { key: 'tech', label: 'Linh kiện & Tủ kính' }
]
const brandFilter = ref('all')
const filteredBrands = computed(() =>
  brandFilter.value === 'all' ? BRANDS : BRANDS.filter(b => b.cat === brandFilter.value)
)

const CHRONICLE = [
  {
    year: '2019',
    title: 'Khởi lập Phòng Giám Tuyển Mô Hình Đầu Tiên',
    body: 'Thành lập tại TP. Hồ Chí Minh với định hướng tách biệt hoàn toàn khỏi thị trường đồ chơi đại trà, nhập khẩu chính ngạch các dòng Die-Cast có bản quyền từ Nhật Bản và châu Âu.',
    facts: ['200 mẫu xe tuyển chọn đầu tiên', 'Quy chuẩn kiểm định ngoại quan 12 bước'],
    img: '/images/catalog-v1/delorean-dmc12.jpg'
  },
  {
    year: '2021',
    title: 'Mở Rộng Tổ Hợp 300 m² & Đường Thử RC',
    body: 'Đầu tư không gian trưng bày kết hợp xưởng dịch vụ kỹ thuật và mặt sân chạy thử chuyên dụng, tạo điểm hẹn cuối tuần cho cộng đồng đam mê cơ khí điều khiển từ xa.',
    facts: ['Vận hành sân thử 300 m²', 'Đại lý ủy quyền của 12 thương hiệu quốc tế'],
    img: '/images/catalog-v1/hpi-rs4.jpg'
  },
  {
    year: '2024',
    title: 'Số Hóa Chứng Nhận Nguồn Gốc & Sàn Đấu Giá',
    body: 'Ra mắt sàn đấu giá trực tuyến cho phiên bản giới hạn và áp dụng Chứng nhận điện tử E-Certificate định danh lịch sử sở hữu cho từng hiện vật giá trị cao.',
    facts: ['Áp dụng chứng thư điện tử E-Cert', 'Ra mắt Thiết kế Kệ Trưng Bày & Báo ARES'],
    img: '/images/catalog-v1/mercedes-300sl.jpg'
  },
  {
    year: '2026',
    title: 'Hoàn Thiện Hệ Sinh Thái & Cố Vấn Thông Minh',
    body: 'Kết nối liền mạch trải nghiệm showroom vật lý với nền tảng trực tuyến tốc độ cao, tích hợp cố vấn AI tra cứu thông số kỹ thuật và hỗ trợ đặt hàng tức thì.',
    facts: ['17+ thương hiệu đối tác toàn cầu', 'Giao nhận & đóng gói bảo vệ chuẩn bảo tàng'],
    img: '/images/catalog-v1/kyosho-countach.jpg'
  }
]
const activeYear = ref(3)

let observer = null
let plateTimer = null

onMounted(async () => {
  window.addEventListener('scroll', handleScroll, { passive: true })
  handleScroll()

  plateTimer = window.setInterval(() => {
    heroPlateIdx.value = (heroPlateIdx.value + 1) % HERO_PLATES.length
  }, 5500)

  if (typeof IntersectionObserver !== 'undefined') {
    observer = new IntersectionObserver(
      entries => {
        for (const entry of entries) {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible')
            observer.unobserve(entry.target)
          }
        }
      },
      { threshold: 0.06 }
    )
    pageRef.value?.querySelectorAll('.at-reveal').forEach(el => observer.observe(el))
  } else {
    pageRef.value?.querySelectorAll('.at-reveal').forEach(el => el.classList.add('is-visible'))
  }

  try {
    const [pRes, bRes] = await Promise.all([
      api.get('/products', { params: { size: 1 } }),
      api.get('/brands')
    ])
    if (pRes.data?.totalElements) liveProductCount.value = pRes.data.totalElements
    if (Array.isArray(bRes.data) && bRes.data.length) liveBrandCount.value = bRes.data.length
  } catch { /* fallback defaults already set */ }
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
  if (plateTimer) window.clearInterval(plateTimer)
  observer?.disconnect()
})
</script>

<style scoped>
/* ==================== LUXURY AUTOMOTIVE MONOGRAPH DESIGN SYSTEM ==================== */
.atelier-about {
  --at-crimson: #800b1b;
  --at-crimson-hover: #9f1239;
  --at-gold: #c89d54;
  --at-obsidian: #0b0c10;
  --at-charcoal: #13151c;
  --at-stone: #f5f3ee;
  --at-white: #ffffff;
  --at-ink: #111214;
  --at-ink-2: #353638;
  --at-muted: #66686e;
  --at-line: rgba(17, 18, 20, 0.12);
  --at-line-dark: rgba(255, 255, 255, 0.13);

  color: var(--at-ink);
  background: var(--at-white);
  font-family: 'Be Vietnam Pro', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
  overflow-x: clip;
}

.at-wrap {
  width: 100%;
  max-width: 1380px;
  margin: 0 auto;
  padding: 0 clamp(20px, 4vw, 48px);
}

.at-sec {
  position: relative;
  padding: clamp(64px, 7vw, 108px) 0;
  border-bottom: 1px solid var(--at-line);
}
.at-sec-white { background: var(--at-white); }
.at-sec-stone { background: var(--at-stone); }
.at-sec-dark {
  background: var(--at-obsidian);
  color: #f8fafc;
  border-bottom-color: var(--at-line-dark);
}

/* Scroll reveal */
.at-reveal {
  opacity: 0;
  transform: translateY(18px);
  transition: opacity 0.6s cubic-bezier(0.22, 1, 0.36, 1), transform 0.6s cubic-bezier(0.22, 1, 0.36, 1);
}
.at-reveal.is-visible {
  opacity: 1;
  transform: translateY(0);
}

.at-eyebrow {
  display: inline-block;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.7rem;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--at-crimson);
  margin-bottom: 10px;
}
.at-eyebrow-gold { color: var(--at-gold); }

.atelier-about .at-heading-lg {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: clamp(1.85rem, 3.1vw, 2.7rem);
  font-weight: 500;
  letter-spacing: -0.02em;
  line-height: 1.15;
  color: var(--at-ink);
}
.atelier-about .at-sec-dark .at-heading-lg {
  color: #ffffff;
}

.at-sec-head {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 28px;
  align-items: end;
  padding-bottom: 28px;
  margin-bottom: 36px;
  border-bottom: 1px solid var(--at-line);
}
.at-head-dark { border-bottom-color: var(--at-line-dark); }
.at-sec-sub {
  font-size: 0.94rem;
  line-height: 1.72;
  color: var(--at-ink-2);
}
.at-head-dark .at-sec-sub { color: #9ca3af; }

/* ==================== 1. HERO ==================== */
.at-hero {
  position: relative;
  min-height: clamp(580px, 84vh, 840px);
  background: var(--at-obsidian);
  color: #ffffff;
  display: flex;
  align-items: stretch;
  overflow: hidden;
}
.at-hero-backdrop {
  position: absolute;
  inset: 0;
  transition: transform 0.35s ease-out;
  will-change: transform;
}
.at-hero-backdrop img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: 0.56;
  filter: contrast(1.06) saturate(1.04);
}
.at-hero-scrim {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(90deg, rgba(11, 12, 16, 0.92) 0%, rgba(11, 12, 16, 0.64) 55%, rgba(11, 12, 16, 0.45) 100%),
    linear-gradient(180deg, rgba(11, 12, 16, 0.4) 0%, transparent 45%, rgba(11, 12, 16, 0.95) 100%);
  pointer-events: none;
}
.at-hero-spot {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.at-hero-grid {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding-top: 34px;
  padding-bottom: 28px;
  gap: 32px;
}

.at-hero-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.14);
}
.at-kicker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.7rem;
  font-weight: 600;
  letter-spacing: 0.16em;
  color: var(--at-gold);
}
.at-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 8px rgba(34, 197, 94, 0.8);
}
.at-mono-loc {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.7rem;
  letter-spacing: 0.12em;
  color: rgba(255, 255, 255, 0.68);
}

.at-hero-main {
  display: grid;
  grid-template-columns: 1.25fr 0.75fr;
  gap: clamp(28px, 4vw, 60px);
  align-items: end;
}
.atelier-about .at-hero-copy h1 {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: clamp(2.4rem, 4.8vw, 4.25rem);
  font-weight: 500;
  line-height: 1.09;
  letter-spacing: -0.02em;
  color: #ffffff;
  margin-bottom: 20px;
}
.at-hero-copy h1 em {
  display: block;
  font-style: italic;
  font-weight: 400;
  color: #f3e5cc;
  margin-top: 4px;
}
.at-hero-lead {
  max-width: 600px;
  font-size: 0.98rem;
  line-height: 1.78;
  color: rgba(255, 255, 255, 0.8);
  margin-bottom: 28px;
}

.at-hero-cta-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 20px;
}
.at-btn-primary {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 13px 26px;
  border-radius: 3px;
  background: linear-gradient(110deg, #980d22, #730916);
  color: #ffffff;
  font-size: 0.84rem;
  font-weight: 600;
  letter-spacing: 0.03em;
  text-decoration: none;
  border: 1px solid rgba(255, 255, 255, 0.14);
  transition: transform 0.2s ease, filter 0.2s ease;
}
.at-btn-primary:hover {
  transform: translateY(-2px);
  filter: brightness(1.1);
  color: #ffffff;
}
.at-btn-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: rgba(255, 255, 255, 0.84);
  font-size: 0.84rem;
  font-weight: 500;
  text-decoration: none;
  padding-bottom: 3px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.28);
  transition: color 0.18s ease, border-color 0.18s ease;
}
.at-btn-link:hover {
  color: #ffffff;
  border-color: var(--at-gold);
}
.at-btn-outline-light {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 13px 24px;
  border-radius: 3px;
  border: 1px solid rgba(255, 255, 255, 0.34);
  color: #ffffff;
  font-size: 0.84rem;
  font-weight: 600;
  text-decoration: none;
  transition: border-color 0.18s ease, background 0.18s ease;
}
.at-btn-outline-light:hover {
  border-color: #ffffff;
  background: rgba(255, 255, 255, 0.08);
  color: #ffffff;
}

/* Hero Featured Plate */
.at-hero-plate {
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 4px;
  background: rgba(15, 17, 24, 0.78);
  backdrop-filter: blur(12px);
  overflow: hidden;
  max-width: 390px;
  justify-self: end;
  width: 100%;
}
.at-plate-thumb {
  position: relative;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  background: #090a0d;
}
.at-plate-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.at-plate-badge {
  position: absolute;
  top: 10px;
  left: 10px;
  padding: 3px 8px;
  background: rgba(11, 12, 16, 0.86);
  border: 1px solid rgba(255, 255, 255, 0.16);
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.62rem;
  letter-spacing: 0.1em;
  color: var(--at-gold);
}
.at-plate-meta {
  padding: 14px 16px;
}
.at-plate-meta small {
  display: block;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.62rem;
  letter-spacing: 0.12em;
  color: #9ca3af;
  margin-bottom: 4px;
}
.at-plate-meta strong {
  display: block;
  font-size: 0.92rem;
  font-weight: 600;
  color: #ffffff;
  margin-bottom: 10px;
}
.at-plate-nav {
  display: flex;
  gap: 6px;
}
.at-plate-nav button {
  flex: 1;
  padding: 4px 0;
  background: transparent;
  border: none;
  border-top: 2px solid rgba(255, 255, 255, 0.18);
  color: rgba(255, 255, 255, 0.55);
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.66rem;
  cursor: pointer;
  text-align: left;
  transition: all 0.2s ease;
}
.at-plate-nav button.active,
.at-plate-nav button:hover {
  border-top-color: var(--at-gold);
  color: #ffffff;
}

/* Flush Telemetry Hairline Bar */
.at-telemetry-strip {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  border-top: 1px solid rgba(255, 255, 255, 0.15);
  padding-top: 20px;
  gap: 20px;
}
.at-tele-item {
  border-left: 1px solid rgba(255, 255, 255, 0.14);
  padding-left: 16px;
}
.at-tele-item:first-child {
  border-left: none;
  padding-left: 0;
}
.at-tele-item dt {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.65rem;
  letter-spacing: 0.14em;
  color: rgba(255, 255, 255, 0.62);
  margin-bottom: 4px;
}
.at-tele-item dd {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: clamp(1.5rem, 2.2vw, 2rem);
  font-weight: 600;
  color: #ffffff;
  margin-bottom: 2px;
}
.at-tele-item span {
  font-size: 0.76rem;
  color: rgba(255, 255, 255, 0.58);
}

/* ==================== STICKY INDEX RAIL ==================== */
.at-index-rail {
  position: sticky;
  top: 56px;
  z-index: 30;
  background: color-mix(in srgb, var(--at-white, #ffffff) 95%, transparent);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--at-line);
}
.at-rail-progress {
  position: absolute;
  left: 0;
  bottom: -1px;
  width: 100%;
  height: 2px;
  background: linear-gradient(90deg, var(--at-crimson), var(--at-gold));
  transform-origin: left center;
}
.at-rail-inner {
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}
.at-rail-brand {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.16em;
  color: var(--at-crimson);
  white-space: nowrap;
}
.at-rail-links {
  display: flex;
  align-items: center;
  gap: clamp(12px, 1.8vw, 24px);
  overflow-x: auto;
  scrollbar-width: none;
}
.at-rail-links::-webkit-scrollbar { display: none; }
.at-rail-links a {
  font-size: 0.78rem;
  font-weight: 500;
  color: var(--at-muted);
  text-decoration: none;
  white-space: nowrap;
  padding: 10px 0;
  transition: color 0.18s ease;
}
.at-rail-links a small {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.66rem;
  color: var(--at-gold);
  margin-right: 3px;
}
.at-rail-links a:hover,
.at-rail-links a.active {
  color: var(--at-ink);
  font-weight: 700;
}

/* ==================== 2. MANIFESTO GALLERY SPREAD ==================== */
.at-manifesto-spread {
  display: grid;
  grid-template-columns: 0.92fr 1.08fr;
  gap: clamp(32px, 4.5vw, 68px);
  align-items: center;
}
.at-man-copy h2 { margin-bottom: 18px; }
.at-lead-body {
  font-size: 0.98rem;
  line-height: 1.8;
  color: var(--at-ink-2);
  margin-bottom: 28px;
}
.at-std-ledger {
  list-style: none;
  border-top: 1px solid var(--at-line);
}
.at-std-ledger li {
  display: grid;
  grid-template-columns: 36px 1fr;
  gap: 14px;
  padding: 16px 0;
  border-bottom: 1px solid var(--at-line);
}
.at-std-num {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.72rem;
  font-weight: 700;
  color: var(--at-crimson);
  padding-top: 3px;
}
.at-std-ledger b {
  display: block;
  font-size: 0.94rem;
  color: var(--at-ink);
  margin-bottom: 3px;
}
.at-std-ledger p {
  font-size: 0.84rem;
  line-height: 1.58;
  color: var(--at-muted);
}

.at-man-gallery {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 14px;
}
.at-mosaic-tall,
.at-mosaic-card {
  position: relative;
  overflow: hidden;
  border-radius: 4px;
  background: var(--at-stone, #e7e5df);
}
.at-mosaic-tall {
  aspect-ratio: 4 / 5;
}
.at-mosaic-stack {
  display: grid;
  grid-template-rows: 1fr 1fr;
  gap: 14px;
}
.at-mosaic-card img,
.at-mosaic-tall img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.6s cubic-bezier(0.22, 1, 0.36, 1);
}
.at-mosaic-tall:hover img,
.at-mosaic-card:hover img {
  transform: scale(1.04);
}
.at-mosaic-tall figcaption,
.at-mosaic-card figcaption {
  position: absolute;
  inset: auto 0 0 0;
  padding: 28px 16px 14px;
  background: linear-gradient(to top, rgba(11, 12, 16, 0.88), transparent);
  color: #ffffff;
}
.at-mosaic-tall small,
.at-mosaic-card small {
  display: block;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.62rem;
  letter-spacing: 0.14em;
  color: var(--at-gold);
  margin-bottom: 3px;
}
.at-mosaic-tall span,
.at-mosaic-card span {
  font-size: 0.82rem;
  line-height: 1.38;
}

/* ==================== 3. PAINT-TO-SAMPLE STUDIO ==================== */
.at-sec-pts {
  background: var(--at-white);
  overflow: hidden;
}
.at-pts-ambient {
  position: absolute;
  inset: 0;
  background: radial-gradient(780px circle at 28% 58%, var(--pts-glow), transparent 68%);
  pointer-events: none;
  transition: background 0.45s ease;
}
.at-pts-rail {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 10px;
  margin-bottom: 24px;
  position: relative;
  z-index: 2;
}
.at-pts-tab {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  background: var(--at-white);
  border: 1px solid var(--at-line);
  border-radius: 4px;
  cursor: pointer;
  text-align: left;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}
.at-pts-tab:hover {
  border-color: var(--sw-hex);
  transform: translateY(-2px);
}
.at-pts-tab.active {
  border-color: var(--sw-hex);
  box-shadow: inset 0 -2px 0 var(--sw-hex), 0 8px 20px rgba(17, 18, 20, 0.06);
}
.at-pts-disc {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  flex-shrink: 0;
  box-shadow: inset 0 2px 5px rgba(255, 255, 255, 0.55), 0 2px 5px rgba(0, 0, 0, 0.2);
}
.at-pts-tab-txt {
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.at-pts-tab-txt b {
  font-size: 0.78rem;
  color: var(--at-ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.at-pts-tab-txt small {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.64rem;
  color: var(--at-muted);
}

.at-pts-stage-grid {
  position: relative;
  z-index: 2;
  display: grid;
  grid-template-columns: 1.3fr 0.7fr;
  border: 1px solid var(--at-line);
  border-radius: 4px;
  background: var(--at-white);
  overflow: hidden;
}
.at-pts-visual {
  position: relative;
  aspect-ratio: 16 / 10;
  background: #101218;
  overflow: hidden;
}
.at-pts-visual img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.at-pts-stamp {
  position: absolute;
  bottom: 14px;
  left: 14px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  background: rgba(11, 12, 16, 0.86);
  color: #ffffff;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.68rem;
  letter-spacing: 0.08em;
  border-radius: 3px;
}
.at-pts-stamp i {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.at-fade-enter-active,
.at-fade-leave-active {
  transition: opacity 0.24s ease;
}
.at-fade-enter-from,
.at-fade-leave-to {
  opacity: 0;
}

.at-pts-sheet {
  padding: clamp(24px, 3vw, 36px);
  border-left: 1px solid var(--at-line);
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.at-pts-origin {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.12em;
  margin-bottom: 8px;
}
.atelier-about .at-pts-sheet h3 {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: 1.48rem;
  font-weight: 600;
  line-height: 1.25;
  color: var(--at-ink);
  margin-bottom: 8px;
}
.at-pts-model {
  font-size: 0.85rem;
  color: var(--at-muted);
  margin-bottom: 12px;
}
.at-pts-model b { color: var(--at-ink); }
.at-pts-desc {
  font-size: 0.89rem;
  line-height: 1.68;
  color: var(--at-ink-2);
  margin-bottom: 20px;
}

.at-pts-gloss-meter {
  margin-bottom: 18px;
}
.at-gloss-top {
  display: flex;
  justify-content: space-between;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.66rem;
  color: var(--at-muted);
  margin-bottom: 6px;
}
.at-gloss-top b { color: var(--at-ink); }
.at-gloss-bar {
  height: 5px;
  background: var(--at-line, #eceae4);
  border-radius: 2px;
  overflow: hidden;
}
.at-gloss-bar i {
  display: block;
  height: 100%;
  transition: width 0.4s ease;
}

.at-pts-specs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  padding: 14px 0;
  border-top: 1px solid var(--at-line);
  border-bottom: 1px solid var(--at-line);
  margin-bottom: 20px;
}
.at-pts-specs dt {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.62rem;
  color: var(--at-muted);
  margin-bottom: 3px;
}
.at-pts-specs dd {
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--at-ink);
}
.at-pts-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px 20px;
  border-radius: 3px;
  color: #ffffff;
  font-size: 0.84rem;
  font-weight: 600;
  text-decoration: none;
  transition: filter 0.18s ease, transform 0.18s ease;
}
.at-pts-action:hover {
  filter: brightness(1.12);
  transform: translateY(-1px);
  color: #ffffff;
}

/* ==================== 4. DARKROOM OPTICAL LAB ==================== */
.at-lab-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 18px;
}
.at-lab-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.at-lab-tabs button {
  padding: 9px 16px;
  border-radius: 3px;
  background: transparent;
  border: 1px solid var(--at-line-dark);
  color: #cbd5e1;
  font-size: 0.82rem;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.18s ease;
}
.at-lab-tabs button small {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  color: var(--at-gold);
  margin-right: 6px;
}
.at-lab-tabs button.active,
.at-lab-tabs button:hover {
  background: #ffffff;
  color: #0b0c10;
  border-color: #ffffff;
}
.at-lab-tabs button.active small { color: var(--at-crimson); }

.at-loupe-switch {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border-radius: 3px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--at-line-dark);
  color: #cbd5e1;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.72rem;
  cursor: pointer;
}
.at-loupe-switch i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #64748b;
}
.at-loupe-switch.on {
  border-color: var(--at-gold);
  color: #ffffff;
}
.at-loupe-switch.on i {
  background: #22c55e;
  box-shadow: 0 0 8px #22c55e;
}

.at-lab-grid {
  display: grid;
  grid-template-columns: 1.38fr 0.62fr;
  border: 1px solid var(--at-line-dark);
  border-radius: 4px;
  overflow: hidden;
  background: var(--at-charcoal);
}
.at-lab-stage {
  position: relative;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  cursor: crosshair;
  background: #050608;
}
.at-lab-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.at-pin {
  position: absolute;
  transform: translate(-50%, -50%);
  width: 32px;
  height: 32px;
  border-radius: 50%;
  border: 1.5px solid #ffffff;
  background: rgba(11, 12, 16, 0.85);
  color: #ffffff;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.68rem;
  font-weight: 700;
  cursor: pointer;
  z-index: 4;
  transition: transform 0.2s ease, background 0.2s ease;
}
.at-pin.active,
.at-pin:hover {
  background: var(--at-crimson);
  border-color: var(--at-gold);
  transform: translate(-50%, -50%) scale(1.18);
}

.at-loupe-lens {
  position: absolute;
  width: 184px;
  height: 184px;
  border-radius: 50%;
  border: 2px solid rgba(200, 157, 84, 0.92);
  box-shadow: 0 18px 46px rgba(0, 0, 0, 0.8), inset 0 0 16px rgba(0, 0, 0, 0.4);
  background-repeat: no-repeat;
  pointer-events: none;
  z-index: 6;
}
.at-loupe-reticle {
  position: absolute;
  inset: 50% auto auto 50%;
  width: 14px;
  height: 14px;
  transform: translate(-50%, -50%);
  border: 1px solid rgba(255, 255, 255, 0.72);
  border-radius: 50%;
}
.at-loupe-badge {
  position: absolute;
  bottom: 10px;
  left: 50%;
  transform: translateX(-50%);
  padding: 2px 7px;
  background: rgba(11, 12, 16, 0.9);
  color: var(--at-gold);
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.58rem;
  letter-spacing: 0.1em;
}

.at-lab-ledger {
  padding: 28px 26px;
  border-left: 1px solid var(--at-line-dark);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 18px;
}
.at-lab-spec-head small {
  display: block;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.65rem;
  letter-spacing: 0.12em;
  color: var(--at-gold);
  margin-bottom: 6px;
}
.atelier-about .at-lab-spec-head h3 {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: 1.3rem;
  font-weight: 500;
  color: #ffffff;
  margin-bottom: 8px;
}
.at-lab-spec-head p {
  font-size: 0.86rem;
  line-height: 1.62;
  color: #9ca3af;
}

.at-lab-callout {
  padding: 16px;
  border-left: 2px solid var(--at-crimson);
  background: rgba(255, 255, 255, 0.03);
}
.at-callout-kicker {
  display: block;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.64rem;
  color: var(--at-gold);
  margin-bottom: 5px;
}
.atelier-about .at-lab-callout h4 {
  font-size: 0.95rem;
  color: #ffffff;
  margin-bottom: 6px;
}
.at-lab-callout p {
  font-size: 0.83rem;
  line-height: 1.58;
  color: #cbd5e1;
  margin-bottom: 10px;
}
.at-callout-tol {
  display: flex;
  justify-content: space-between;
  padding-top: 8px;
  border-top: 1px solid var(--at-line-dark);
  font-size: 0.76rem;
}
.at-callout-tol span { color: #9ca3af; }
.at-callout-tol b { color: #ffffff; font-family: 'JetBrains Mono', ui-monospace, monospace; }

.at-pin-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.at-pin-list button {
  text-align: left;
  padding: 8px 12px;
  border-radius: 3px;
  background: transparent;
  border: 1px solid var(--at-line-dark);
  color: #cbd5e1;
  font-size: 0.78rem;
  cursor: pointer;
  transition: all 0.16s ease;
}
.at-pin-list button small {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  color: var(--at-gold);
  margin-right: 8px;
}
.at-pin-list button.active,
.at-pin-list button:hover {
  border-color: #ffffff;
  background: rgba(255, 255, 255, 0.06);
  color: #ffffff;
}

/* ==================== 5. SPLIT CURTAIN & SCALE HORIZON ==================== */
.at-split-presets {
  display: flex;
  justify-content: flex-end;
  gap: 6px;
}
.at-split-presets button {
  padding: 7px 14px;
  border-radius: 3px;
  border: 1px solid var(--at-line);
  background: var(--at-white);
  font-size: 0.76rem;
  font-weight: 600;
  color: var(--at-ink-2);
  cursor: pointer;
  transition: all 0.16s ease;
}
.at-split-presets button.active,
.at-split-presets button:hover {
  background: var(--at-ink);
  color: #ffffff;
  border-color: var(--at-ink);
}

.at-curtain {
  position: relative;
  aspect-ratio: 21 / 9;
  min-height: 340px;
  border-radius: 4px;
  overflow: hidden;
  border: 1px solid var(--at-line);
  cursor: ew-resize;
  user-select: none;
  touch-action: none;
  background: #0b0c10;
  margin-bottom: 56px;
}
.at-curtain-layer { position: absolute; inset: 0; }
.at-curtain-layer img { width: 100%; height: 100%; object-fit: cover; }
.at-curtain-tag {
  position: absolute;
  bottom: 20px;
  padding: 14px 18px;
  border-radius: 3px;
  background: rgba(11, 12, 16, 0.86);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(255, 255, 255, 0.14);
  color: #ffffff;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.at-curtain-tag.left { left: 20px; }
.at-curtain-tag.right { right: 20px; text-align: right; }
.at-curtain-tag small {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.62rem;
  letter-spacing: 0.12em;
  color: var(--at-gold);
}
.at-curtain-tag b { font-size: 0.96rem; }
.at-curtain-tag span { font-size: 0.76rem; color: #cbd5e1; }

.at-curtain-handle {
  position: absolute;
  top: 0;
  bottom: 0;
  width: 2px;
  background: #ffffff;
  z-index: 5;
}
.at-handle-knob {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: #ffffff;
  color: #111214;
  display: grid;
  place-items: center;
  font-weight: 700;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.35);
}

/* Proportional Horizon */
.at-horizon-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 18px;
}
.atelier-about .at-horizon-head h3 {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: 1.5rem;
  font-weight: 500;
}
.at-horizon-hint {
  font-size: 0.8rem;
  color: var(--at-muted);
}

.at-horizon-board {
  border: 1px solid var(--at-line);
  border-radius: 4px;
  overflow: hidden;
}
.at-ruler-lineup {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  padding: 26px 24px 20px;
  background-color: var(--at-stone, #faf9f6);
  background-image:
    linear-gradient(to right, rgba(128, 128, 140, 0.08) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(128, 128, 140, 0.08) 1px, transparent 1px);
  background-size: 24px 24px;
  border-bottom: 1px solid var(--at-line);
  overflow-x: auto;
}
.at-ruler-car {
  background: transparent;
  border: none;
  border-bottom: 2px solid transparent;
  padding: 6px 8px 10px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  color: #7c7e85;
  transition: color 0.2s ease, border-color 0.2s ease, transform 0.2s ease;
}
.at-ruler-car:hover {
  color: var(--at-ink);
  transform: translateY(-2px);
}
.at-ruler-car.active {
  color: var(--at-crimson);
  border-bottom-color: var(--at-crimson);
}
.at-rcar-dim {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.66rem;
}
.at-rcar-svg-wrap svg {
  width: 100%;
  height: auto;
  display: block;
}
.at-rcar-ratio {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: 1.15rem;
  font-weight: 600;
}

.at-horizon-detail {
  display: grid;
  grid-template-columns: 0.85fr 1.15fr;
  background: var(--at-white);
}
.at-hd-img {
  aspect-ratio: 16 / 10;
  overflow: hidden;
  border-right: 1px solid var(--at-line);
}
.at-hd-img img { width: 100%; height: 100%; object-fit: cover; }
.at-hd-copy {
  padding: 26px 32px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 14px;
}
.at-hd-top {
  display: flex;
  align-items: center;
  gap: 12px;
}
.at-hd-badge {
  padding: 4px 10px;
  background: var(--at-crimson);
  color: #ffffff;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.72rem;
  font-weight: 700;
  border-radius: 2px;
}
.at-hd-top small {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.7rem;
  color: var(--at-muted);
}
.at-hd-copy p {
  font-size: 0.92rem;
  line-height: 1.66;
  color: var(--at-ink-2);
}
.at-hd-specs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  padding: 12px 0;
  border-top: 1px solid var(--at-line);
  border-bottom: 1px solid var(--at-line);
}
.at-hd-specs dt {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.62rem;
  color: var(--at-muted);
  margin-bottom: 3px;
}
.at-hd-specs dd { font-size: 0.88rem; font-weight: 600; color: var(--at-ink); }
.at-text-cta {
  font-size: 0.84rem;
  font-weight: 700;
  color: var(--at-crimson);
  text-decoration: none;
}
.at-text-cta:hover { text-decoration: underline; }

/* ==================== 6. VISUAL BENTO ECOSYSTEM ==================== */
.at-bento-grid {
  display: grid;
  grid-template-columns: repeat(12, 1fr);
  gap: 14px;
}
.at-bento-tile {
  position: relative;
  border-radius: 4px;
  overflow: hidden;
  min-height: 300px;
  background: var(--at-obsidian);
  text-decoration: none;
  color: #ffffff;
  border: 1px solid var(--at-line);
}
.at-bento-tile.wide-7 { grid-column: span 7; min-height: 360px; }
.at-bento-tile.wide-5 { grid-column: span 5; min-height: 360px; }
.at-bento-tile.col-4 { grid-column: span 4; min-height: 310px; }
.at-bento-tile.wide-12 { grid-column: span 12; min-height: 250px; }

.at-bento-tile img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.6s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.4s ease;
}
.at-bento-tile:hover img {
  transform: scale(1.05);
}
.at-bento-scrim {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(11, 12, 16, 0.25) 0%, rgba(11, 12, 16, 0.52) 45%, rgba(11, 12, 16, 0.93) 100%);
}
.at-bento-content {
  position: relative;
  z-index: 2;
  height: 100%;
  padding: 22px 24px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
.at-bento-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.at-bento-num {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.72rem;
  font-weight: 700;
  padding: 3px 8px;
  background: rgba(11, 12, 16, 0.78);
  border: 1px solid rgba(255, 255, 255, 0.18);
  color: var(--at-gold);
}
.at-bento-tag {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.64rem;
  letter-spacing: 0.14em;
  color: rgba(255, 255, 255, 0.75);
}
.atelier-about .at-bento-bottom h3 {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: 1.32rem;
  font-weight: 600;
  color: #ffffff;
  margin-bottom: 6px;
}
.at-bento-bottom p {
  font-size: 0.84rem;
  line-height: 1.56;
  color: rgba(255, 255, 255, 0.78);
  max-width: 560px;
  margin-bottom: 10px;
}
.at-bento-cta {
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--at-gold);
}
.at-bento-tile:hover .at-bento-cta { color: #ffffff; }

/* ==================== 7. COMPACT MARQUE DIRECTORY & CHRONICLE ==================== */
.at-brand-filters {
  display: flex;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 6px;
}
.at-brand-filters button {
  padding: 7px 14px;
  border-radius: 3px;
  border: 1px solid var(--at-line);
  background: var(--at-white);
  font-size: 0.76rem;
  font-weight: 600;
  color: var(--at-ink-2);
  cursor: pointer;
  transition: all 0.16s ease;
}
.at-brand-filters button.active,
.at-brand-filters button:hover {
  background: var(--at-crimson);
  border-color: var(--at-crimson);
  color: #ffffff;
}

.at-marque-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  border-top: 1px solid var(--at-line);
  border-left: 1px solid var(--at-line);
  margin-bottom: 56px;
}
.at-marque-row {
  display: grid;
  grid-template-columns: 36px 1fr 18px;
  align-items: center;
  gap: 14px;
  padding: 14px 18px;
  border-right: 1px solid var(--at-line);
  border-bottom: 1px solid var(--at-line);
  text-decoration: none;
  color: inherit;
  transition: background 0.18s ease;
}
.at-marque-row:hover {
  background: var(--at-stone, #faf9f6);
}
.at-marque-row img {
  width: 34px;
  height: 34px;
  object-fit: contain;
}
.at-mq-info b {
  display: block;
  font-size: 0.88rem;
  color: var(--at-ink);
}
.at-mq-info small {
  font-size: 0.74rem;
  color: var(--at-muted);
}
.at-mq-arrow {
  color: var(--at-muted);
  font-size: 0.85rem;
  transition: transform 0.18s ease, color 0.18s ease;
}
.at-marque-row:hover .at-mq-arrow {
  transform: translate(2px, -2px);
  color: var(--at-crimson);
}
.at-marque-all {
  background: var(--at-stone);
}
.at-mq-plus {
  width: 34px;
  height: 34px;
  border-radius: 6px;
  background: var(--at-crimson);
  color: #ffffff;
  display: grid;
  place-items: center;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.78rem;
  font-weight: 700;
}

.at-chr-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 18px;
}
.at-year-tabs {
  display: flex;
  gap: 6px;
}
.at-year-tabs button {
  padding: 7px 18px;
  border-radius: 3px;
  border: 1px solid var(--at-line);
  background: var(--at-white);
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.78rem;
  font-weight: 700;
  color: var(--at-ink-2);
  cursor: pointer;
}
.at-year-tabs button.active {
  background: var(--at-obsidian);
  border-color: var(--at-obsidian);
  color: #ffffff;
}

.at-chr-spread {
  display: grid;
  grid-template-columns: 160px 1.15fr 0.85fr;
  border: 1px solid var(--at-line);
  border-radius: 4px;
  overflow: hidden;
  background: var(--at-stone);
}
.at-chr-numeral {
  padding: 32px 24px;
  font-family: 'Playfair Display', Georgia, serif;
  font-size: 2.8rem;
  font-weight: 600;
  color: var(--at-crimson);
  border-right: 1px solid var(--at-line);
}
.at-chr-body { padding: 32px; }
.atelier-about .at-chr-body h3 {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: 1.4rem;
  margin-bottom: 10px;
}
.at-chr-body p {
  font-size: 0.92rem;
  line-height: 1.7;
  color: var(--at-ink-2);
  margin-bottom: 16px;
}
.at-chr-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.at-chr-chips span {
  padding: 5px 12px;
  border-radius: 2px;
  background: var(--at-white);
  border: 1px solid var(--at-line);
  font-size: 0.76rem;
  font-weight: 600;
}
.at-chr-photo { border-left: 1px solid var(--at-line); overflow: hidden; }
.at-chr-photo img { width: 100%; height: 100%; min-height: 230px; object-fit: cover; }

/* ==================== 8. CONCIERGE & GOVERNANCE ==================== */
.at-concierge-hero {
  position: relative;
  border-radius: 4px;
  overflow: hidden;
  background: var(--at-obsidian);
  color: #ffffff;
  margin-bottom: 28px;
}
.at-concierge-hero img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: 0.42;
}
.at-concierge-scrim {
  position: absolute;
  inset: 0;
  background: linear-gradient(95deg, rgba(11, 12, 16, 0.95) 0%, rgba(11, 12, 16, 0.78) 65%, rgba(11, 12, 16, 0.45) 100%);
}
.at-concierge-inner {
  position: relative;
  z-index: 2;
  padding: clamp(32px, 5vw, 56px);
  max-width: 820px;
}
.atelier-about .at-concierge-inner h2 {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: clamp(1.75rem, 3vw, 2.45rem);
  font-weight: 500;
  color: #ffffff;
  margin-bottom: 12px;
}
.at-concierge-inner p {
  font-size: 0.94rem;
  line-height: 1.72;
  color: rgba(255, 255, 255, 0.8);
  margin-bottom: 24px;
}
.at-visit-strip {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
  padding: 18px 0;
  border-top: 1px solid rgba(255, 255, 255, 0.16);
  border-bottom: 1px solid rgba(255, 255, 255, 0.16);
  margin-bottom: 24px;
}
.at-visit-strip dt {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 0.64rem;
  color: var(--at-gold);
  margin-bottom: 4px;
}
.at-visit-strip dd { font-size: 0.92rem; font-weight: 600; }
.at-concierge-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.at-gov-ledger {
  display: grid;
  grid-template-columns: 1fr 1fr;
  border: 1px solid var(--at-line);
  border-radius: 4px;
  background: var(--at-white);
}
.at-gov-col {
  padding: 30px 32px;
  scroll-margin-top: 120px;
}
.at-gov-col:first-child {
  border-right: 1px solid var(--at-line);
}
.atelier-about .at-gov-col h3 {
  font-family: 'Playfair Display', Georgia, serif;
  font-size: 1.24rem;
  margin-bottom: 10px;
}
.at-gov-col p {
  font-size: 0.88rem;
  line-height: 1.75;
  color: var(--at-ink-2);
}

/* ==================== RESPONSIVE ==================== */
@media (max-width: 1080px) {
  .at-hero-main,
  .at-sec-head,
  .at-manifesto-spread,
  .at-pts-stage-grid,
  .at-lab-grid,
  .at-horizon-detail,
  .at-chr-spread,
  .at-gov-ledger {
    grid-template-columns: 1fr;
  }
  .at-hero-plate { justify-self: start; }
  .at-telemetry-strip { grid-template-columns: repeat(2, 1fr); }
  .at-pts-rail { grid-template-columns: repeat(3, 1fr); }
  .at-pts-sheet,
  .at-lab-ledger,
  .at-hd-img,
  .at-gov-col:first-child {
    border-left: none;
    border-right: none;
    border-top: 1px solid var(--at-line);
  }
  .at-lab-ledger { border-top-color: var(--at-line-dark); }
  .at-chr-numeral { border-right: none; border-bottom: 1px solid var(--at-line); padding: 20px 28px; }
  .at-chr-photo { border-left: none; border-top: 1px solid var(--at-line); }
  .at-marque-grid { grid-template-columns: repeat(2, 1fr); }
  .at-bento-tile.wide-7,
  .at-bento-tile.wide-5,
  .at-bento-tile.col-4 {
    grid-column: span 6;
  }
}

@media (max-width: 680px) {
  .at-rail-brand { display: none; }
  .at-telemetry-strip,
  .at-man-gallery,
  .at-pts-rail,
  .at-marque-grid,
  .at-visit-strip {
    grid-template-columns: 1fr;
  }
  .at-bento-tile.wide-7,
  .at-bento-tile.wide-5,
  .at-bento-tile.col-4,
  .at-bento-tile.wide-12 {
    grid-column: span 12;
  }
  .at-curtain-tag.right { display: none; }
}

@media (prefers-reduced-motion: reduce) {
  .at-reveal { opacity: 1; transform: none; transition: none; }
  .at-hero-backdrop { transition: none; }
}
</style>

<style>
html[data-mode="dark"] .atelier-about {
  --at-crimson: #fb7185;
  --at-crimson-hover: #f43f5e;
  --at-gold: #e5b869;
  --at-stone: #1a1c24;
  --at-white: #121319;
  --at-ink: #f4f5f8;
  --at-ink-2: #d1d5db;
  --at-muted: #9ca3af;
  --at-line: rgba(255, 255, 255, 0.14);
}
html[data-mode="dark"] .atelier-about .at-sec-white {
  background: #121319;
  color: #f4f5f8;
}
html[data-mode="dark"] .atelier-about .at-sec-stone {
  background: #1a1c24;
  color: #f4f5f8;
}
html[data-mode="dark"] .atelier-about .at-index-rail {
  background: rgba(18, 19, 25, 0.94);
  border-bottom-color: rgba(255, 255, 255, 0.12);
}
</style>
