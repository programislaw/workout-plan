import SwiftUI

struct AddExerciseView: View {
    let day: DaySummary
    let onAdded: (WorkoutEntry) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var exercises: [Exercise] = []
    @State private var search = ""
    @State private var selected: Exercise?
    @State private var sets = 3
    @State private var reps = 10
    @State private var weight = ""
    @State private var saving = false
    @State private var error: String?

    private var filtered: [Exercise] {
        search.isEmpty ? exercises : exercises.filter {
            $0.name.localizedCaseInsensitiveContains(search) || $0.muscleGroup.localizedCaseInsensitiveContains(search)
        }
    }
    private var groups: [(String, [Exercise])] {
        Dictionary(grouping: filtered, by: \.muscleGroup).sorted { $0.key < $1.key }
    }
    private var weightValue: Double? { Double(weight.replacingOccurrences(of: ",", with: ".")) }

    var body: some View {
        NavigationStack {
            Group {
                if let ex = selected { details(ex) } else { picker }
            }
            .navigationTitle(selected == nil ? "Wybierz ćwiczenie" : "Parametry")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    if selected == nil { Button("Anuluj") { dismiss() } }
                    else { Button("Wstecz") { selected = nil } }
                }
            }
            .task {
                do { exercises = try await APIClient.shared.exercises() }
                catch { self.error = "Nie udało się pobrać listy ćwiczeń." }
            }
        }
    }

    private var picker: some View {
        List {
            if let error { Text(error).foregroundStyle(.red) }
            ForEach(groups, id: \.0) { group, items in
                Section(group) {
                    ForEach(items) { ex in
                        Button { selected = ex } label: {
                            Label(ex.name, systemImage: ex.icon).foregroundStyle(.primary)
                        }
                    }
                }
            }
        }
        .searchable(text: $search, prompt: "Szukaj ćwiczenia")
    }

    private func details(_ ex: Exercise) -> some View {
        Form {
            Section {
                Label(ex.name, systemImage: ex.icon).font(.headline)
                Text("Dzień: \(day.label)").foregroundStyle(.secondary)
            }
            Section("Parametry") {
                Stepper("Serie: \(sets)", value: $sets, in: 1...20)
                Stepper("Powtórzenia: \(reps)", value: $reps, in: 1...100)
                HStack {
                    Text("Ciężar")
                    TextField("0", text: $weight).keyboardType(.decimalPad).multilineTextAlignment(.trailing)
                    Text("kg").foregroundStyle(.secondary)
                }
            }
            if let error { Section { Text(error).foregroundStyle(.red) } }
            Section {
                Button {
                    save(ex)
                } label: {
                    HStack { Spacer(); if saving { ProgressView() } else { Text("Dodaj do planu").bold() }; Spacer() }
                }
                .disabled(saving || weightValue == nil || (weightValue ?? -1) < 0)
            }
        }
    }

    private func save(_ ex: Exercise) {
        guard let w = weightValue else { return }
        saving = true
        Task {
            defer { saving = false }
            do {
                let new = try await APIClient.shared.add(
                    day: day.day, CreateEntryRequest(exerciseId: ex.id, sets: sets, reps: reps, weightKg: w))
                onAdded(new)
                dismiss()
            } catch { self.error = "Nie udało się zapisać ćwiczenia." }
        }
    }
}
