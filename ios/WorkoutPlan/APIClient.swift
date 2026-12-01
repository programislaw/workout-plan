import Foundation

enum APIConfig {
    /// Symulator iOS: localhost działa. Na prawdziwym iPhonie wpisz adres IP komputera, np. http://192.168.1.10:8080
    static let baseURL = URL(string: "http://localhost:8080/api")!
}

struct APIClient {
    static let shared = APIClient()

    private func request<T: Decodable>(_ path: String, method: String = "GET", body: Data? = nil) async throws -> T {
        var req = URLRequest(url: APIConfig.baseURL.appendingPathComponent(path))
        req.httpMethod = method
        req.timeoutInterval = 15
        if let body {
            req.httpBody = body
            req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }
        let (data, resp) = try await URLSession.shared.data(for: req)
        guard let http = resp as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
            throw URLError(.badServerResponse)
        }
        return try JSONDecoder().decode(T.self, from: data)
    }

    func days() async throws -> [DaySummary] { try await request("days") }
    func entries(day: String) async throws -> [WorkoutEntry] { try await request("days/\(day)/entries") }
    func exercises() async throws -> [Exercise] { try await request("exercises") }

    func add(day: String, _ r: CreateEntryRequest) async throws -> WorkoutEntry {
        try await request("days/\(day)/entries", method: "POST", body: try JSONEncoder().encode(r))
    }

    func delete(entryId: Int) async throws {
        var req = URLRequest(url: APIConfig.baseURL.appendingPathComponent("entries/\(entryId)"))
        req.httpMethod = "DELETE"
        let (_, resp) = try await URLSession.shared.data(for: req)
        guard let http = resp as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
            throw URLError(.badServerResponse)
        }
    }
}
