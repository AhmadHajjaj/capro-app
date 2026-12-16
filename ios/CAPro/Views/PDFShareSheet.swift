import SwiftUI

// قبل المشاركة: جودة الملف وقفل بكلمة سر
struct PDFShareSheet: View {
    let doc: ScanDoc

    @EnvironmentObject private var settings: Settings
    @Environment(\.dismiss) private var dismiss
    @State private var locking = false
    @State private var password = ""

    // كلمة السر 4 أحرف على الأقل
    private var valid: Bool { !locking || password.count >= 4 }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Text("جودة الملف")
                        .font(.custom("Alexandria", size: 15).weight(.semibold))
                        .foregroundStyle(Color.muted)

                    ForEach(PdfQuality.allCases) { q in
                        let on = settings.pdfQuality == q
                        Button {
                            settings.pdfQuality = q
                        } label: {
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(q.label).fontWeight(.semibold)
                                    Text(q.hint).font(.footnote).foregroundStyle(Color.muted)
                                }
                                Spacer()
                                if on { Image("ic_check_circle").foregroundStyle(Color.accent) }
                            }
                            .padding(.horizontal, 16)
                            .padding(.vertical, 12)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(on ? Color.accent.opacity(0.14) : Color.raised, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(on ? Color.accent : .clear, lineWidth: 1.5))
                        }
                        .buttonStyle(.plain)
                    }

                    Toggle(isOn: $locking) {
                        Label("قفل الملف بكلمة سر", image: "ic_lock").fontWeight(.semibold)
                    }
                    .tint(Color.accent)
                    .padding(.top, 4)

                    if locking {
                        VStack(alignment: .leading, spacing: 6) {
                            SecureField("كلمة السر", text: $password)
                                .textInputAutocapitalization(.never)
                                .autocorrectionDisabled()
                                .padding(14)
                                .background(Color.surface, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                                .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(Color.line))
                                .onChange(of: password) { value in
                                    // إنجليزي وأرقام فقط، بحد 32
                                    let filtered = String(value.filter { $0.isASCII && !$0.isWhitespace }.prefix(32))
                                    if filtered != value { password = filtered }
                                }
                            Text("4 أحرف أو أرقام على الأقل")
                                .font(.footnote)
                                .foregroundStyle(Color.muted)
                        }
                    }

                    ShareLink(
                        item: PDFExport(doc: doc, quality: settings.pdfQuality, password: locking ? password : nil),
                        preview: SharePreview(doc.title)
                    ) {
                        Label("مشاركة", image: "ic_ios_share")
                            .font(.custom("Alexandria", size: 17).weight(.bold))
                            .frame(maxWidth: .infinity, minHeight: 54)
                            .foregroundStyle(Color.onAccent)
                            .background(Color.accent, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                    .disabled(!valid)
                    .padding(.top, 8)
                }
                .padding(20)
            }
            .background(Color.bg.ignoresSafeArea())
            .navigationTitle("مشاركة PDF")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("إغلاق") { dismiss() }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}
