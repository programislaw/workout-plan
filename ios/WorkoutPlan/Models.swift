import Foundation

struct DaySummary: Codable, Identifiable, Hashable {
    let day: String          // MONDAY ... SUNDAY
    let label: String        // Poniedziałek ...
    let exerciseCount: Int
    var id: String { day }
}

struct Exercise: Codable, Identifiable, Hashable {
    let id: Int
    let name: String
    let muscleGroup: String
    let icon: String         // nazwa SF Symbol
}

struct WorkoutEntry: Codable, Identifiable, Hashable {
    let id: Int
    let day: String
    let exerciseId: Int
    let name: String
    let icon: String
    let muscleGroup: String
    let sets: Int
    let reps: Int
    let weightKg: Double
}

struct CreateEntryRequest: Codable {
    let exerciseId: Int
    let sets: Int
    let reps: Int
    let weightKg: Double
}

func formatKg(_ v: Double) -> String {
    v.truncatingRemainder(dividingBy: 1) == 0 ? "\(Int(v)) kg" : String(format: "%.1f kg", v)
}
