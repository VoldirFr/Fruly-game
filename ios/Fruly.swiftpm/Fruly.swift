import SwiftUI
import SceneKit
import UIKit

@main
struct Fruly: App {
    var body: some Scene { WindowGroup { Home() } }
}

struct Home: View {
    @StateObject private var game = Race()
    @State private var redeem = false
    @State private var code = ""
    @State private var note = ""
    @Environment(\.scenePhase) private var phase

    var body: some View {
        ZStack {
            SceneView(scene: game.world, pointOfView: game.eye, options: [.rendersContinuously])
                .ignoresSafeArea()
                .contentShape(Rectangle())
                .gesture(DragGesture(minimumDistance: 0).onEnded { game.touch($0.translation) })
            VStack(spacing: 8) {
                HStack {
                    Text("\(game.steps) PAS").font(.title.bold())
                    Spacer()
                    Label("\(game.balance)", systemImage: "circle.fill").foregroundColor(.yellow)
                    if game.playing {
                        Button { game.paused.toggle() } label: {
                            Image(systemName: game.paused ? "play.fill" : "pause.fill").padding(10)
                        }
                    }
                }.padding(12).background(Color(red: 0.06, green: 0.28, blue: 0.23), in: Capsule())
                if !game.cue.isEmpty {
                    Text(game.cue).bold().padding(10).background(Color.pink, in: Capsule())
                }
                if !game.playing {
                    Text("La course aux Früly").font(.largeTitle.bold()).minimumScaleFactor(0.65)
                        .lineLimit(1).shadow(radius: 3)
                    Text("Record • \(game.best) pas").bold().shadow(radius: 2)
                }
                Spacer()
                if !game.playing {
                    Text("Glisse ← → pour changer de voie, ↑ pour sauter et ↓ pour rouler.")
                        .multilineTextAlignment(.center).padding(10)
                        .background(.black.opacity(0.6), in: RoundedRectangle(cornerRadius: 16))
                    Button(game.skinName) { game.changeSkin() }
                        .buttonStyle(.borderedProminent).tint(.indigo)
                    Button(game.steps == 0 ? "Jouer" : "Rejouer") { game.start(); note = "" }
                        .buttonStyle(.borderedProminent).tint(.pink).controlSize(.large)
                    Button("Entrer un code") { code = ""; redeem = true }
                        .buttonStyle(.borderedProminent).tint(.teal)
                    if !note.isEmpty { Text(note).bold().shadow(radius: 2) }
                }
            }.foregroundColor(.white).padding()
        }
        .onChange(of: phase) { if $0 != .active && game.playing { game.paused = true } }
        .alert("Code cadeau", isPresented: $redeem) {
            TextField("8 lettres", text: $code).textInputAutocapitalization(.characters).autocorrectionDisabled()
            Button("Valider") { note = game.claim(code) }
            Button("Annuler", role: .cancel) {}
        }
    }
}

final class Race: NSObject, ObservableObject {
    @Published var balance = UserDefaults.standard.integer(forKey: "coins")
    @Published var best = UserDefaults.standard.integer(forKey: "best")
    @Published var steps = 0
    @Published var playing = false
    @Published var paused = false { didSet { previous = 0 } }
    @Published var cue = ""
    let world = SCNScene(), eye = SCNNode()
    private let fruit = SCNNode(), track = SCNNode()
    private var models = [String: SCNGeometry]()
    private var feet = [SCNNode]()
    private var timer: CADisplayLink?
    private var previous: Double = 0
    private var lane = 0
    private var time: Float = 0, gap: Float = 0, speed: Float = 10
    private var jump: Float = 0, roll: Float = 0, ice: Float = 0, flight: Float = 0, height: Float = 0
    private var rows = [Row]()
    @Published var skinName = "Fraise  ›"
    private var skin = 0, airLane = 1, airCount = 0
    private var nextBonus: Float = 7

    private final class Row {
        let type: String, mask: Int
        let node = SCNNode()
        var passed = false
        var broken = -1
        var blades = [SCNNode]()
        init(_ type: String, _ mask: Int) { self.type = type; self.mask = mask }
    }

    private func model(_ name: String, _ parent: SCNNode, _ x: Float = 0, _ y: Float = 0) -> SCNNode {
        if models[name] == nil {
            guard let url = Bundle.module.url(forResource: name, withExtension: "mesh"),
                  let packed = try? NSData(contentsOf: url, options: []),
                  let raw = try? packed.decompressed(using: .zlib) else { fatalError(name) }
            let bytes = raw as Data
            let count = bytes.count / 40
            func channel(_ semantic: SCNGeometrySource.Semantic, _ offset: Int, _ size: Int) -> SCNGeometrySource {
                SCNGeometrySource(data: bytes, semantic: semantic, vectorCount: count, usesFloatComponents: true,
                                  componentsPerVector: size, bytesPerComponent: 4, dataOffset: offset, dataStride: 40)
            }
            let indices = SCNGeometryElement(indices: (0..<count).map { Int32($0) }, primitiveType: .triangles)
            let geo = SCNGeometry(sources: [channel(.vertex,0,3),channel(.normal,12,3),channel(.color,24,4)], elements: [indices])
            let surface = SCNMaterial()
            surface.isDoubleSided = true
            surface.lightingModel = .lambert
            geo.materials = [surface]
            models[name] = geo
        }
        let n = SCNNode(geometry: models[name])
        n.position = SCNVector3(x,y,0)
        parent.addChildNode(n)
        return n
    }

    override init() {
        super.init()
        world.background.contents = UIColor(red: 0.43, green: 0.8, blue: 1, alpha: 1)
        let root = world.rootNode
        for n in [eye, track, fruit] { root.addChildNode(n) }
        let camera = SCNCamera()
        camera.fieldOfView = 75
        eye.camera = camera
        for kind in [SCNLight.LightType.ambient, .directional] {
            let light = SCNNode()
            light.light = SCNLight()
            light.light?.type = kind
            light.light?.intensity = kind == .ambient ? 680 : 800
            light.eulerAngles = SCNVector3(-0.9,-0.5,0)
            root.addChildNode(light)
        }
        _ = model("room",root)
        _ = model("roof",root)
        for i in 0..<18 { model("plank",track).position.z = 6 - 4*Float(i) }
        _ = model("berry",fruit,0,0.91)
        func ball(_ x: Float,_ y: Float,_ z: Float,_ r: CGFloat,_ color: UIColor) -> SCNNode {
            let shape = SCNSphere(radius: r)
            shape.firstMaterial?.diffuse.contents = color
            let n = SCNNode(geometry: shape)
            n.position = SCNVector3(x,y,z)
            fruit.addChildNode(n)
            return n
        }
        for s: Float in [-1,1] {
            _ = ball(s*0.16,1,0.17,0.14,.white)
            _ = ball(s*0.16,1,0.28,0.085,.black)
            _ = ball(s*0.16,1.03,0.36,0.024,.white)
            _ = ball(s*0.55,0.81,0,0.12,.systemRed)
            feet.append(ball(s*0.18,0.17,0,0.16,.systemPink))
        }
        _ = ball(0,0.74,0.17,0.08,.black)
        placeCamera()
    }

    func changeSkin() {
        skin = (skin+1)%3
        skinName = ["Fraise  ›","Yaourt fraise  ›","Yaourt myrtille  ›"][skin]
        let name = ["berry","pink","blue"][skin]
        let sample = model(name,SCNNode())
        fruit.childNodes[0].geometry = sample.geometry
        for n in fruit.childNodes.dropFirst() where !feet.contains(n) && n.position.z > 0 {
            n.position.z += skin == 1 ? 0.37 : skin == 0 ? -0.37 : 0
        }
    }

    func claim(_ text: String) -> String {
        guard text.uppercased() == "FRULYBOX" else { return "Code invalide" }
        let store = UserDefaults.standard
        guard !store.bool(forKey:"frulybox") else { return "Code déjà utilisé" }
        balance += 1000
        store.set(balance,forKey:"coins")
        store.set(true,forKey:"frulybox")
        return "+ 1 000 pièces"
    }

    func start() {
        rows.forEach { $0.node.removeFromParentNode() }
        rows.removeAll()
        time = 0; gap = 0; steps = 0; lane = 0; height = 0
        roll = 0; jump = 0; flight = 0; ice = 0; nextBonus = 7
        fruit.position = SCNVector3Zero
        paused = false; playing = true
        timer?.invalidate()
        let display = CADisplayLink(target: self, selector: #selector(frame(_:)))
        timer = display
        display.add(to: .main, forMode: .common)
    }

    func touch(_ delta: CGSize) {
        guard playing && !paused else { return }
        if abs(delta.width) > max(16,abs(delta.height)) {
            lane = max(-1,min(1,lane + (delta.width > 0 ? 1 : -1)))
        } else if flight <= 0 && jump == 0 && roll == 0 {
            if delta.height > 15 { roll = 0.62 } else { jump = 0.8 }
        }
    }

    private func placeCamera() {
        eye.position = SCNVector3(fruit.position.x*0.32,4.2 + height*0.62,9.4)
        eye.look(at: SCNVector3(0,0.7 + height*1.22,-6))
    }

    private func spawn() {
        var target = Int.random(in: 0...2)
        if flight > 0 {
            if airCount > 0 && airCount % 5 == 0 { airLane = airLane == 1 ? (Bool.random() ? 0 : 2) : 1 }
            airCount += 1
            target = airLane
        }
        var mask = 1 << target
        var kind = ["rack","plates","mixer","toast","pin","wave","coin"].randomElement()!
        if flight > 0 { kind = "coin" }
        else if time >= nextBonus {
            kind = Bool.random() ? "ice" : "flight"
            nextBonus = time + 13
        }
        if kind == "rack" && Bool.random() { mask = 7 ^ mask }
        if ["mixer","pin","wave"].contains(kind) { mask = 7 }
        let row = Row(kind,mask)
        let n = row.node
        n.position.z = -speed*1.85
        world.rootNode.addChildNode(n)
        rows.append(row)
        let x = Float(target-1)*1.35
        switch kind {
        case "rack":
            _ = model(kind,n)
            for i in 0..<3 {
                let xx = Float(i-1)*1.35
                let blade = model("blade",n,xx,3.96)
                blade.position.z = 0.42
                if mask & (1 << i) != 0 {
                    row.blades.append(blade)
                    _ = model("target",n,xx,0.03)
                }
            }
        case "mixer":
            _ = model(kind,n)
            if Int.random(in: 0..<3) == 0 { row.broken = Int.random(in: 0...2) }
            for i in 0..<3 {
                let w = model("whisk",n,Float(i-1)*1.35)
                if i == row.broken {
                    w.position.y = -1.13
                    let smoke = SCNParticleSystem()
                    smoke.particleColor = .black
                    smoke.particleLifeSpan = 0.8
                    smoke.birthRate = 16
                    smoke.particleSize = 0.26
                    smoke.emittingDirection = SCNVector3(0,1,0)
                    smoke.particleVelocity = 2
                    smoke.spreadingAngle = 18
                    let vent = SCNNode()
                    vent.position = SCNVector3(w.position.x,1.35,0)
                    vent.addParticleSystem(smoke)
                    n.addChildNode(vent)
                } else { row.blades.append(w) }
            }
        case "pin":
            let pin = model("pin",n,0,0.52)
            pin.eulerAngles.z = .pi/2
        case "wave":
            let water = SCNBox(width: 4.1,height: 0.88,length: 0.82,chamferRadius: 0.32)
            water.firstMaterial?.diffuse.contents = UIColor.systemTeal.withAlphaComponent(0.82)
            let crest = SCNNode(geometry: water)
            crest.position.y = 0.44
            n.addChildNode(crest)
        case "toast":
            _ = model("toaster",n,x < 0 ? -3.4 : 3.4)
            for _ in 0..<6 { row.blades.append(model("toast",n,x)) }
        case "plates": _ = model(kind,n,x)
        default: _ = model(kind,n,x,flight > 0 ? 6.35 : 0.85)
        }
    }

    @objc private func frame(_ link: CADisplayLink) {
        guard playing && !paused else { return }
        let dt = previous == 0 ? Float(0) : min(0.05,Float(link.timestamp-previous))
        previous = link.timestamp
        time += dt; steps = Int(time*5)
        speed = min(28,10+time*0.18)
        let travel = dt*speed
        track.position.z = (track.position.z+travel).truncatingRemainder(dividingBy: 4)
        gap -= dt
        if gap <= 0 { spawn(); gap = flight > 0 ? 0.18 : max(0.94,1.55-time*0.005) }
        jump = max(0,jump-dt); roll = max(0,roll-dt)
        ice = max(0,ice-dt); flight = max(0,flight-dt)
        height = min(5.55,max(0,height+(flight > 0 ? 13 : -11)*dt))
        fruit.position.x += (Float(lane)*1.35-fruit.position.x)*min(1,dt*14)
        fruit.position.y = height + 10*jump*(0.8-jump)
        fruit.eulerAngles = SCNVector3(0,.pi,roll*2*Float.pi/0.62)
        fruit.scale.y = roll > 0 ? 0.52 : 1
        fruit.childNodes.first?.geometry?.firstMaterial?.multiply.contents = ice > 0 ? UIColor.cyan : UIColor.white
        feet[0].position.z = sin(time*14)*0.18
        feet[1].position.z = -feet[0].position.z
        placeCamera()
        var hint = flight > 0 ? "VOL" : ice > 0 ? "SURGÉLATION" : ""
        for row in rows {
            let n = row.node
            n.position.z += travel
            let eta = -n.position.z/speed
            if row.type == "rack" {
                let t = min(1,max(0,(1.26-eta)/0.64))
                for blade in row.blades {
                    blade.position.y = 3.96*(1-t*t)
                    blade.eulerAngles.z = t == 0 ? 0.08*sin(time*47) : 0
                }
                n.isHidden = height > 2
            }
            if row.type == "pin" { n.eulerAngles.x = n.position.z/0.52 }
            if row.type == "toast" {
                let x = Float(row.mask.trailingZeroBitCount-1)*1.35
                let origin: Float = x < 0 ? -3.4 : 3.4
                for (i,slice) in row.blades.enumerated() {
                    let u = min(1,max(0,((1.26-eta)/0.64-Float(i)*0.28)/0.55))
                    slice.isHidden = u == 0
                    slice.scale.z = 0.415
                    slice.eulerAngles.x = u*Float.pi/2
                    slice.position.x = origin + (x-origin)*u
                    slice.position.y = (0.1+Float(i)*0.2)*u + 10*u*(1-u)
                    slice.position.z = -0.62*u
                }
            }
            if row.type == "mixer" { for whisk in row.blades { whisk.eulerAngles.y = time*10 } }
            if row.type == "coin" { n.childNodes.first?.eulerAngles.y = time*4 }
            if row.passed { continue }
            if eta > 0 && eta < 1.32 && hint.isEmpty {
                switch row.type {
                case "rack","plates": hint = "ÉVITE LA VOIE"
                case "mixer": hint = "ROULADE"
                case "toast","wave","pin": hint = "SAUTE"
                default: break
                }
            }
            if eta > 0 { continue }
            row.passed = true
            let actual = Int((fruit.position.x/1.35).rounded())+1
            guard row.mask & (1 << actual) != 0 else { continue }
            switch row.type {
            case "coin":
                guard let coin = n.childNodes.first, abs(coin.position.y-fruit.position.y-0.8)<1 else { continue }
                balance += 1
                UserDefaults.standard.set(balance,forKey:"coins")
            case "ice": ice = 7
            case "flight": flight = 7; airLane = actual; airCount = 0
            default:
                if row.type == "pin" && ice > 0 && height == 0 && jump == 0 {
                    let back = n.clone()
                    world.rootNode.addChildNode(back)
                    back.runAction(.sequence([.group([.moveBy(x: 0,y: 0,z: -32,duration: 0.9),
                        .rotateBy(x: -61.5,y: 0,z: 0,duration: 0.9)]),.removeFromParentNode()]))
                }
                let jumps = ["toast","pin","wave"].contains(row.type) && fruit.position.y > 0.95
                if height > 0 || ice > 0 || jumps || (row.type == "mixer" && roll > 0 && row.broken != actual) {
                    n.removeFromParentNode()
                    continue
                }
                playing = false; timer?.invalidate(); timer = nil
                best = max(best,steps)
                UserDefaults.standard.set(best,forKey:"best")
                fruit.eulerAngles = SCNVector3Zero
                fruit.scale.y = 1
                cue = "FIN DE COURSE"
                return
            }
            n.removeFromParentNode()
        }
        rows.removeAll { row in
            if row.node.position.z < 1.6 && row.node.parent != nil { return false }
            row.node.removeFromParentNode()
            return true
        }
        if hint != cue { cue = hint }
    }
}
