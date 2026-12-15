import AVFoundation

// أصوات التطبيق نفسها من Android
enum Sound: String, CaseIterable {
    case splash, shutter, success, tick, error, delete, unlock
}

enum Sounds {
    static var enabled = true
    private static var players: [Sound: AVAudioPlayer] = [:]

    static func setup() {
        try? AVAudioSession.sharedInstance().setCategory(.ambient, options: [.mixWithOthers])
        for s in Sound.allCases {
            guard let url = Bundle.main.url(forResource: s.rawValue, withExtension: "m4a"),
                  let p = try? AVAudioPlayer(contentsOf: url) else { continue }
            p.prepareToPlay()
            players[s] = p
        }
    }

    static func play(_ sound: Sound) {
        guard enabled, let p = players[sound] else { return }
        p.currentTime = 0
        p.play()
    }
}
