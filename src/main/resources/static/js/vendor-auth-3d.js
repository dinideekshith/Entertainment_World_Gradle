(() => {
    const reducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    let targetX = 0.5;
    let targetY = 0.5;
    let curX = 0.5;
    let curY = 0.5;

    const shell = document.querySelector('.vendor-auth-shell');
    const authBox = document.getElementById('vendor-auth-box');

    if (!reducedMotion) {
        window.addEventListener('pointermove', (e) => {
            targetX = e.clientX / (window.innerWidth || 1);
            targetY = e.clientY / (window.innerHeight || 1);
        }, { passive: true });
    }

    // Subtle smooth 3D micro-tilt on the glassmorphic auth card (paused while typing)
    if (authBox && !reducedMotion) {
        authBox.addEventListener('pointermove', (e) => {
            if (window.innerWidth <= 900) return;
            const active = document.activeElement;
            if (active && authBox.contains(active) && /INPUT|TEXTAREA|SELECT/.test(active.tagName)) {
                authBox.style.transform = '';
                return;
            }
            const r = authBox.getBoundingClientRect();
            const px = (e.clientX - r.left) / r.width - 0.5;
            const py = (e.clientY - r.top) / r.height - 0.5;
            authBox.style.transform = `perspective(1200px) rotateX(${-py * 3}deg) rotateY(${px * 4}deg)`;
        });
        authBox.addEventListener('pointerleave', () => {
            authBox.style.transform = '';
        });
    }

    // Three.js 3D Morphing Golden/Violet Ribbon Sculpture, Light Rings, Bokeh & Glass Bubbles
    function initVendor3D() {
        const canvas = document.getElementById('vendor-3d-canvas');
        if (!canvas || !shell || !window.THREE) return;

        try {
            const THREE = window.THREE;
            const renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true });
            const getSize = () => ({
                w: shell.clientWidth || window.innerWidth,
                h: shell.clientHeight || window.innerHeight
            });
            let { w, h } = getSize();
            renderer.setSize(w, h, false);
            renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));

            const scene = new THREE.Scene();
            const camera = new THREE.PerspectiveCamera(44, w / h, 0.1, 100);
            camera.position.set(0, 0, 10.5);

            // Cinematic Lighting
            scene.add(new THREE.AmbientLight(0xF5ECFF, 1.0));
            const goldLight = new THREE.PointLight(0xF5B841, 6.8, 32);
            goldLight.position.set(-1.5, 2.5, 5.5);
            scene.add(goldLight);
            const violetLight = new THREE.PointLight(0x8B5CF6, 5.8, 32);
            violetLight.position.set(-5.0, -2.5, 4.5);
            scene.add(violetLight);
            const crimsonLight = new THREE.PointLight(0xE91E4D, 3.6, 26);
            crimsonLight.position.set(4.5, -1.5, 4.0);
            scene.add(crimsonLight);

            // Hero 3D Sculpture Group positioned gracefully in the left-center stage
            const sculptureGroup = new THREE.Group();
            const updatePos = () => {
                if (w <= 900) {
                    sculptureGroup.position.set(0, 1.6, -1.6);
                    sculptureGroup.scale.setScalar(0.62);
                } else {
                    sculptureGroup.position.set(-1.55, 0, 0);
                    sculptureGroup.scale.setScalar(1.0);
                }
            };
            updatePos();

            // 1. Sleek Iridescent Torus-Knot Ribbon Sculpture
            const knotGeo = new THREE.TorusKnotGeometry(1.55, 0.28, 180, 28, 2, 3);
            const knotMat = new THREE.MeshPhysicalMaterial({
                color: 0xF5B841,
                emissive: 0x5B21B6,
                emissiveIntensity: 0.35,
                roughness: 0.14,
                metalness: 0.82,
                clearcoat: 1.0,
                clearcoatRoughness: 0.08
            });
            const knotMesh = new THREE.Mesh(knotGeo, knotMat);
            sculptureGroup.add(knotMesh);

            // Subtle Wireframe Aura Around the Knot
            const knotWire = new THREE.Mesh(
                new THREE.TorusKnotGeometry(1.68, 0.31, 90, 14, 2, 3),
                new THREE.MeshBasicMaterial({ color: 0xC084FC, wireframe: true, transparent: true, opacity: 0.18 })
            );
            sculptureGroup.add(knotWire);

            // 2. Three Tilted Glowing Orbital Halo Rings
            const ringSpecs = [
                { r: 2.75, tube: 0.022, color: 0xFFD166, op: 0.72, rx: 1.15, ry: 0.35 },
                { r: 3.25, tube: 0.018, color: 0xA855F7, op: 0.58, rx: -0.85, ry: 0.55 },
                { r: 3.75, tube: 0.014, color: 0xF5B841, op: 0.42, rx: 0.62, ry: -0.78 }
            ];
            const rings = ringSpecs.map((s) => {
                const m = new THREE.Mesh(
                    new THREE.TorusGeometry(s.r, s.tube, 14, 110),
                    new THREE.MeshBasicMaterial({ color: s.color, transparent: true, opacity: s.op, blending: THREE.AdditiveBlending })
                );
                m.rotation.set(s.rx, s.ry, 0);
                sculptureGroup.add(m);
                return m;
            });

            scene.add(sculptureGroup);

            // 3. Depth-of-Field Golden & Violet Bokeh Stardust Field
            const dustCount = 340;
            const dustPos = new Float32Array(dustCount * 3);
            const dustCol = new Float32Array(dustCount * 3);
            const cGold = new THREE.Color(0xFFD166);
            const cViolet = new THREE.Color(0xC084FC);
            for (let i = 0; i < dustCount; i++) {
                dustPos[i * 3] = (Math.random() - 0.5) * 20;
                dustPos[i * 3 + 1] = (Math.random() - 0.5) * 12;
                dustPos[i * 3 + 2] = (Math.random() - 0.5) * 7 - 1.5;
                const c = i % 3 === 0 ? cViolet : cGold;
                dustCol[i * 3] = c.r;
                dustCol[i * 3 + 1] = c.g;
                dustCol[i * 3 + 2] = c.b;
            }
            const dustGeo = new THREE.BufferGeometry();
            dustGeo.setAttribute('position', new THREE.BufferAttribute(dustPos, 3));
            dustGeo.setAttribute('color', new THREE.BufferAttribute(dustCol, 3));
            const dustPoints = new THREE.Points(
                dustGeo,
                new THREE.PointsMaterial({ size: 0.07, vertexColors: true, transparent: true, opacity: 0.78, blending: THREE.AdditiveBlending })
            );
            scene.add(dustPoints);

            // 4. Floating Translucent Glass Bubbles
            const bubbles = [];
            const bGeo = new THREE.SphereGeometry(1, 24, 24);
            const bSpecs = [
                { x: -5.2, y: 2.2, z: 1.6, r: 0.45 },
                { x: -4.6, y: -2.5, z: 1.8, r: 0.54 },
                { x: -0.3, y: 2.9, z: 0.9, r: 0.36 },
                { x: -0.1, y: -2.7, z: 1.3, r: 0.42 },
                { x: 4.9, y: 2.6, z: 0.7, r: 0.34 },
                { x: 5.1, y: -2.3, z: 1.0, r: 0.40 },
                { x: -3.0, y: 3.1, z: -0.6, r: 0.28 },
                { x: 1.4, y: -3.0, z: 0.5, r: 0.30 }
            ];
            bSpecs.forEach((b, idx) => {
                const m = new THREE.Mesh(
                    bGeo,
                    new THREE.MeshPhysicalMaterial({
                        color: idx % 2 === 0 ? 0xFDE68A : 0xE9D5FF,
                        emissive: idx % 2 === 0 ? 0xA97835 : 0x7C3AED,
                        emissiveIntensity: 0.22,
                        roughness: 0.06,
                        transparent: true,
                        opacity: 0.38,
                        clearcoat: 1.0
                    })
                );
                m.scale.setScalar(b.r);
                m.position.set(b.x, b.y, b.z);
                const spec = new THREE.Mesh(bGeo, new THREE.MeshBasicMaterial({ color: 0xFFFFFF, transparent: true, opacity: 0.75 }));
                spec.scale.setScalar(0.16);
                spec.position.set(-0.35, 0.38, 0.74);
                m.add(spec);
                scene.add(m);
                bubbles.push({ mesh: m, base: b, phase: idx * 0.85, speed: 0.001 + (idx % 3) * 0.0003 });
            });

            window.addEventListener('resize', () => {
                const sz = getSize();
                w = sz.w;
                h = sz.h;
                camera.aspect = w / h;
                camera.updateProjectionMatrix();
                renderer.setSize(w, h, false);
                updatePos();
            });

            const animate = (t) => {
                if (!document.hidden) {
                    if (!reducedMotion) {
                        curX += (targetX - curX) * 0.06;
                        curY += (targetY - curY) * 0.06;

                        shell.style.setProperty('--mx', `${(curX * 100).toFixed(2)}%`);
                        shell.style.setProperty('--my', `${(curY * 100).toFixed(2)}%`);

                        knotMesh.rotation.y += 0.0055;
                        knotMesh.rotation.x += 0.0032;
                        knotWire.rotation.y = knotMesh.rotation.y * 0.92;
                        knotWire.rotation.x = knotMesh.rotation.x * 0.92;

                        rings[0].rotation.z += 0.006;
                        rings[1].rotation.z -= 0.005;
                        rings[2].rotation.z += 0.004;

                        sculptureGroup.rotation.y = (curX - 0.5) * 0.42;
                        sculptureGroup.rotation.x = (0.5 - curY) * 0.28;

                        dustPoints.rotation.y = (curX - 0.5) * 0.16 + Math.sin(t * 0.0002) * 0.08;
                        dustPoints.rotation.x = (0.5 - curY) * 0.12;

                        bubbles.forEach((b) => {
                            b.mesh.position.y = b.base.y + Math.sin(t * b.speed + b.phase) * 0.24;
                            b.mesh.position.x = b.base.x + Math.cos(t * b.speed * 0.8 + b.phase) * 0.15;
                        });
                    }
                    renderer.render(scene, camera);
                }
                requestAnimationFrame(animate);
            };
            requestAnimationFrame(animate);
        } catch (_) {
            // Silent fallback to CSS spotlight beams
        }
    }

    if (document.readyState === 'complete') initVendor3D();
    else window.addEventListener('load', initVendor3D);
})();
