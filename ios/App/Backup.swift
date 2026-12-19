import SwiftUI
import UniformTypeIdentifiers

private struct ExportDocument: FileDocument {
    static let readableContentTypes: [UTType] = [.json]
    let data: Data

    init(data: Data) { self.data = data }
    init(configuration: ReadConfiguration) throws {
        guard let bytes = configuration.file.regularFileContents else { throw JournalBackup.Failure.invalid }
        data = bytes
    }
    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: data)
    }
}

struct BackupPanel: View {
    @EnvironmentObject private var store: Store
    @State private var document: ExportDocument?
    @State private var exporting = false
    @State private var preparing = false
    @State private var message = ""

    var body: some View {
        Form {
            Section {
                Button("Export Backup") {
                    let snapshot = store.journal
                    preparing = true
                    Task {
                        defer { preparing = false }
                        do {
                            let bytes = try await Task.detached { try JournalBackup.export(snapshot) }.value
                            document = ExportDocument(data: bytes)
                            exporting = true
                        } catch { message = error.localizedDescription }
                    }
                }
                if preparing { ProgressView("Preparing backup…") }
            } footer: {
                Text("Your JSON backup includes your journal, preferences and sealed letters. Anyone with the file can read them. Choose a private location. The file is unencrypted.")
            }
            Section {
                RestoreButton()
            } footer: {
                Text("Restore a Dear December backup from an iPhone or iPad. This replaces the journal on this device. Backups can be up to 16 MiB.")
            }
            if !message.isEmpty { Text(message) }
        }
        .disabled(preparing)
        .navigationTitle("Backup & Restore")
        .fileExporter(isPresented: $exporting, document: document, contentType: .json,
                      defaultFilename: "Dear December " + Activity.key(.now)) { result in
            document = nil
            switch result {
            case .success: message = "Backup saved."
            case .failure(let error): message = error.localizedDescription
            }
        }
    }
}

struct RestoreButton: View {
    @EnvironmentObject private var store: Store
    @State private var choosing = false
    @State private var reading = false
    @State private var candidate: Journal?
    @State private var confirm = false
    @State private var errorText = ""
    @State private var showError = false

    var body: some View {
        Button(reading ? "Checking Backup…" : "Restore Backup") { choosing = true }
            .disabled(reading)
            .fileImporter(isPresented: $choosing, allowedContentTypes: [.json]) { result in
                reading = true
                Task {
                    defer { reading = false }
                    do {
                        let url = try result.get()
                        candidate = try await Task.detached { try JournalBackup.read(url) }.value
                        confirm = true
                    } catch {
                        errorText = error.localizedDescription
                        showError = true
                    }
                }
            }
            .alert("Replace This Journal?", isPresented: $confirm, presenting: candidate) { journal in
                Button("Cancel", role: .cancel) { candidate = nil }
                Button("Restore", role: .destructive) {
                    candidate = nil
                    store.replaceJournal(with: journal)
                }
            } message: { journal in
                Text("This backup has \(journal.goals.count) goals and \(journal.goals.reduce(0) { $0 + $1.entries.count }) entries. Restoring replaces all local data, including letters and settings. This cannot be undone.")
            }
            .alert("Couldn’t Restore Backup", isPresented: $showError) {
                Button("OK", role: .cancel) {}
            } message: { Text(errorText) }
    }
}

struct AboutPanel: View {
    @EnvironmentObject private var store: Store
    @State private var confirmDeletion = false
    private var version: String {
        let info = Bundle.main.infoDictionary ?? [:]
        return (info["CFBundleShortVersionString"] as? String ?? "") + " (" + (info["CFBundleVersion"] as? String ?? "") + ")"
    }

    var body: some View {
        Form {
            Section("Dear December") {
                LabeledContent("Version", value: version)
                Link("Privacy Policy", destination: URL(string: "https://aymanizz.github.io/dear-december/privacy/")!)
                Link("Help & Support", destination: URL(string: "https://aymanizz.github.io/dear-december/support/")!)
                NavigationLink("Open Source Licenses") {
                    List {
                        license("Dear December · MIT", "LICENSE")
                        license("Kotlin · Apache 2.0", "material-symbols.txt")
                    }.navigationTitle("Open Source Licenses")
                }
            }
            Section {
                Button("Delete All Data", role: .destructive) { confirmDeletion = true }
            }
        }
        .navigationTitle("About")
        .alert("Delete All Data?", isPresented: $confirmDeletion) {
            Button("Cancel", role: .cancel) {}
            Button("Delete All Data", role: .destructive) { store.replaceJournal(with: nil) }
        } message: {
            Text("Permanently delete all goals, activity, letters, memories, reminders and preferences on this device? Exported backups will remain. This cannot be undone.")
        }
    }

    private func license(_ title: String, _ resource: String) -> some View {
        NavigationLink(title) {
            ScrollView {
                if let url = Bundle.main.url(forResource: resource, withExtension: nil),
                   let text = try? String(contentsOf: url, encoding: .utf8) {
                    Text(text).font(.footnote).textSelection(.enabled).padding()
                } else { Text("License unavailable.") }
            }.navigationTitle(title)
        }
    }
}
