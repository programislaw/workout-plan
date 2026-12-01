import SwiftUI

struct DayDetailView: View {
    let day: DaySummary
    @State private var entries: [WorkoutEntry] = []
    @State private var showAdd = false
    @State private var error: String?

    var body: some View {
        List {
            ForEach(entries) { e in
                HStack(spacing: 14) {
                    Image(systemName: e.icon)
                        .font(.title2)
                        .frame(width: 40, height: 40)
                        .background(Color.accentColor.opacity(0.15), in: RoundedRectangle(cornerRadius: 10))
                    VStack(alignment: .leading, spacing: 2) {
                        Text(e.name).font(.headline)
                        Text("\(e.sets) × \(e.reps) powt. · \(formatKg(e.weightKg))")
                            .font(.subheadline).foregroundStyle(.secondary)
                    }
                }
            }
            .onDelete(perform: delete)
        }
        .navigationTitle(day.label)
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                Button { showAdd = true } label: { Image(systemName: "plus") }
            }
        }
        .overlay {
            if entries.isEmpty {
                VStack(spacing: 8) {
                    Image(systemName: "figure.strengthtraining.traditional").font(.largeTitle)
                    Text("Brak ćwiczeń. Dotknij +, aby dodać.").foregroundStyle(.secondary)
                }
            }
        }
        .sheet(isPresented: $showAdd) {
            AddExerciseView(day: day) { new in entries.append(new) }
        }
        .alert("Błąd", isPresented: Binding(get: { error != nil }, set: { if !$0 { error = nil } })) {
            Button("OK", role: .cancel) {}
        } message: { Text(error ?? "") }
        .task { await load() }
    }

    private func load() async {
        do { entries = try await APIClient.shared.entries(day: day.day) }
        catch { self.error = "Nie udało się pobrać ćwiczeń." }
    }

    private func delete(at offsets: IndexSet) {
        let toDelete = offsets.map { entries[$0] }
        Task {
            for e in toDelete {
                do {
                    try await APIClient.shared.delete(entryId: e.id)
                    entries.removeAll { $0.id == e.id }
                } catch { self.error = "Nie udało się usunąć ćwiczenia." }
            }
        }
    }
}
