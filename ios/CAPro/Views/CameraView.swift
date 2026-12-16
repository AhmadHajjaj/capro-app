import AVFoundation
import SwiftUI

// شاشة الكاميرا: الجودة والفلتر قبل التصوير
struct CameraView: View {
    let mode: ScanMode
    var onFinish: ([UIImage]) -> Void

    @EnvironmentObject private var settings: Settings
    @Environment(\.dismiss) private var dismiss
    @StateObject private var camera = CameraModel()

    @State private var batch = false
    @State private var shots: [UIImage] = []
    @State private var showQuality = false
    @State private var busy = false
    @State private var cropTarget: CropTarget?

    struct CropTarget: Identifiable {
        let id = UUID()
        let url: URL
    }

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()

            if camera.available {
                CameraPreview(session: camera.session)
                    .ignoresSafeArea()
            }

            VStack {
                topBar
                Spacer()
                if camera.denied {
                    notice("يلزم السماح باستخدام الكاميرا من الإعدادات")
                } else if !camera.available {
                    notice("الكاميرا غير متاحة على هذا الجهاز")
                }
                bottomBar
            }
            .padding()
        }
        .statusBarHidden()
        .task { await camera.start(quality: settings.captureQuality) }
        .onChange(of: settings.captureQuality) { q in camera.reconfigure(q) }
        .onDisappear { camera.stop() }
        .sheet(isPresented: $showQuality) {
            QualitySheet()
        }
        .fullScreenCover(item: $cropTarget) { target in
            CropSheet(url: target.url, turns: 0) {
                cropTarget = nil
            } onDone: { data in
                cropTarget = nil
                if let image = UIImage(data: data) { onFinish([image]) }
            }
        }
    }

    private var topBar: some View {
        HStack {
            Button { dismiss() } label: { roundIcon("xmark") }
            Spacer()
            Button { showQuality = true } label: {
                Text(settings.captureQuality.label)
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 6)
                    .background(.black.opacity(0.6), in: Capsule())
            }
        }
    }

    private var bottomBar: some View {
        VStack(spacing: 14) {
            filters

            if mode == .document {
                HStack(spacing: 0) {
                    modeButton("فردي", on: !batch) { Sounds.play(.tick); batch = false }
                    modeButton("دفعة", on: batch) { Sounds.play(.tick); batch = true }
                }
                .background(.black.opacity(0.6), in: Capsule())
            }

            ZStack {
                Button(action: shoot) {
                    Circle()
                        .strokeBorder(.white, lineWidth: 4)
                        .frame(width: 76, height: 76)
                        .overlay(Circle().fill(.white).padding(7))
                }
                .disabled(busy || !camera.available)

                if batch && !shots.isEmpty {
                    HStack {
                        Spacer()
                        Button { onFinish(shots) } label: {
                            Text("تم (\(shots.count))")
                                .font(.body.weight(.semibold))
                                .foregroundStyle(.black)
                                .padding(.horizontal, 18)
                                .padding(.vertical, 12)
                                .background(.white, in: Capsule())
                        }
                    }
                }
            }
        }
    }

    private var filters: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(PageFilter.allCases) { f in
                    let on = settings.filter == f
                    Button { Sounds.play(.tick); settings.filter = f } label: {
                        Text(f.label)
                            .font(.footnote.weight(.semibold))
                            .foregroundStyle(on ? Color.black : Color.white)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 6)
                            .background(on ? Color.white : Color.black.opacity(0.6), in: Capsule())
                    }
                }
            }
        }
    }

    private func modeButton(_ title: String, on: Bool, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.footnote.weight(.semibold))
                .foregroundStyle(on ? Color.black : Color.white)
                .padding(.horizontal, 18)
                .padding(.vertical, 8)
                .background(on ? Color.white : Color.clear, in: Capsule())
        }
    }

    private func roundIcon(_ name: String) -> some View {
        Image(name)
            .font(.title3)
            .foregroundStyle(.white)
            .frame(width: 40, height: 40)
            .background(.black.opacity(0.6), in: Circle())
    }

    private func notice(_ text: String) -> some View {
        Text(text)
            .foregroundStyle(.white)
            .multilineTextAlignment(.center)
            .padding()
    }

    private func shoot() {
        guard !busy else { return }
        busy = true
        Sounds.play(.shutter)
        camera.capture { image in
            busy = false
            guard let image else { return }
            if batch && mode == .document {
                // الدفعة تنضبط تلقائياً
                Task {
                    let cropped = await Task.detached(priority: .userInitiated) { Crop.autoCrop(image) }.value
                    shots.append(cropped)
                }
            } else {
                // الصورة الواحدة تفتح القص للمراجعة
                let url = Storage.shared.temp("shot-\(UUID().uuidString).jpg")
                if let data = image.jpegData(compressionQuality: 0.95) {
                    try? data.write(to: url, options: .atomic)
                    cropTarget = CropTarget(url: url)
                }
            }
        }
    }
}

// ورقة اختيار الجودة
struct QualitySheet: View {
    @EnvironmentObject private var settings: Settings
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("جودة الالتقاط")
                .font(.headline)
                .padding(.top, 8)

            ForEach(CaptureQuality.allCases) { q in
                let on = settings.captureQuality == q
                Button {
                    settings.captureQuality = q
                    dismiss()
                } label: {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(q.label)
                            .font(.body.weight(.semibold))
                        Text(q.hint)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(14)
                    .background(on ? Color.accent.opacity(0.25) : Color.raised, in: RoundedRectangle(cornerRadius: 14))
                }
                .buttonStyle(.plain)
            }

            Spacer()
        }
        .padding(20)
        .presentationDetents([.medium])
    }
}

// معاينة الكاميرا
struct CameraPreview: UIViewRepresentable {
    let session: AVCaptureSession

    func makeUIView(context: Context) -> CameraPreviewHost {
        let view = CameraPreviewHost()
        view.preview.session = session
        view.preview.videoGravity = .resizeAspectFill
        return view
    }

    func updateUIView(_ uiView: CameraPreviewHost, context: Context) {}
}

final class CameraPreviewHost: UIView {
    override class var layerClass: AnyClass { AVCaptureVideoPreviewLayer.self }

    var preview: AVCaptureVideoPreviewLayer { layer as! AVCaptureVideoPreviewLayer }
}

// إدارة الجلسة والتصوير
@MainActor
final class CameraModel: NSObject, ObservableObject {
    let session = AVCaptureSession()
    @Published var available = false
    @Published var denied = false

    private let output = AVCapturePhotoOutput()
    private let queue = DispatchQueue(label: "capro.camera")
    private var pending: ((UIImage?) -> Void)?
    private var quality: CaptureQuality = .standard

    func start(quality: CaptureQuality) async {
        self.quality = quality
        guard await AVCaptureDevice.requestAccess(for: .video) else {
            denied = true
            return
        }
        let session = self.session
        let output = self.output
        let device = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .back)
        queue.async {
            guard let device, let input = try? AVCaptureDeviceInput(device: device) else {
                Task { @MainActor in self.available = false }
                return
            }
            session.beginConfiguration()
            if session.inputs.isEmpty, session.canAddInput(input) { session.addInput(input) }
            if session.outputs.isEmpty, session.canAddOutput(output) { session.addOutput(output) }
            session.sessionPreset = Self.preset(quality, in: session)
            session.commitConfiguration()
            if !session.isRunning { session.startRunning() }
            Task { @MainActor in self.available = true }
        }
    }

    func reconfigure(_ quality: CaptureQuality) {
        self.quality = quality
        let session = self.session
        queue.async {
            session.beginConfiguration()
            session.sessionPreset = Self.preset(quality, in: session)
            session.commitConfiguration()
        }
    }

    func stop() {
        let session = self.session
        queue.async {
            if session.isRunning { session.stopRunning() }
        }
    }

    func capture(_ done: @escaping (UIImage?) -> Void) {
        pending = done
        let output = self.output
        let want = quality
        let session = self.session
        queue.async {
            let settings = AVCapturePhotoSettings()
            // أقرب دقة مدعومة لدقة Android
            let camera = (session.inputs.first as? AVCaptureDeviceInput)?.device
            let dims = camera?.activeFormat.supportedMaxPhotoDimensions ?? []
            let goal = Int(want.width) * Int(want.height)
            var best: CMVideoDimensions?
            var bestGap = Int.max
            for d in dims {
                let gap = abs(Int(d.width) * Int(d.height) - goal)
                if gap < bestGap {
                    bestGap = gap
                    best = d
                }
            }
            if let best { settings.maxPhotoDimensions = best }
            output.capturePhoto(with: settings, delegate: self)
        }
    }

    nonisolated private static func preset(_ quality: CaptureQuality, in session: AVCaptureSession) -> AVCaptureSession.Preset {
        let wanted: AVCaptureSession.Preset
        switch quality {
        case .high: wanted = .photo
        case .standard: wanted = .high
        case .fast: wanted = .medium
        }
        return session.canSetSessionPreset(wanted) ? wanted : .high
    }
}

extension CameraModel: AVCapturePhotoCaptureDelegate {
    nonisolated func photoOutput(_ output: AVCapturePhotoOutput, didFinishProcessingPhoto photo: AVCapturePhoto, error: Error?) {
        let image = photo.fileDataRepresentation().flatMap { UIImage(data: $0) }
        Task { @MainActor in
            self.pending?(image)
            self.pending = nil
        }
    }
}
