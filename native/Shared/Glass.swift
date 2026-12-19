import SwiftUI

extension Color {
    static let mintLesson = Color(red: 0.56, green: 1.0, blue: 0.89)
    static let mutedLesson = Color(red: 0.84, green: 0.91, blue: 0.98)
    static let midnight = Color(red: 0.045, green: 0.082, blue: 0.18)
}

// The widget draws its own light and reflections. WidgetKit does not expose the wallpaper.
struct LessonBackdrop: View {
    var compact = false
    @Environment(\.colorScheme) private var scheme
    @Environment(\.accessibilityReduceTransparency) private var solid

    var body: some View {
        let dark = compact || scheme == .dark
        let base = dark ? Color.midnight : Color(red: 0.83, green: 0.91, blue: 1)
        GeometryReader { proxy in
            let w = proxy.size.width
            let h = proxy.size.height
            ZStack {
                base
                if !solid {
                    RadialGradient(colors: [.teal.opacity(dark ? 0.68 : 0.43), .clear],
                                   center: UnitPoint(x: 0.05, y: 0.04),
                                   startRadius: 0, endRadius: w * 0.87)
                    RadialGradient(colors: [.indigo.opacity(dark ? 0.86 : 0.46), .clear],
                                   center: UnitPoint(x: 1, y: compact ? 1 : 0.58),
                                   startRadius: 0, endRadius: w * 0.95)
                    Path { path in
                        path.move(to: CGPoint(x: 0, y: h * 0.72))
                        path.addCurve(to: CGPoint(x: w, y: h * 0.20),
                                      control1: CGPoint(x: w * 0.60, y: h * 0.75),
                                      control2: CGPoint(x: w * 0.37, y: h * 0.14))
                        path.addLine(to: CGPoint(x: w, y: h))
                        path.addLine(to: CGPoint(x: 0, y: h))
                        path.closeSubpath()
                    }
                    .fill(LinearGradient(colors: [.cyan.opacity(0.38), .clear],
                                         startPoint: .topLeading, endPoint: .bottomTrailing))
                }
            }
        }
        .accessibilityHidden(true)
    }
}

struct GlassRim<S: InsettableShape>: View {
    let shape: S
    @Environment(\.colorSchemeContrast) private var contrast

    var body: some View {
        shape.strokeBorder(
            LinearGradient(colors: [.white.opacity(0.94), .white.opacity(0.15),
                                    .white.opacity(0.05), .white.opacity(0.66)],
                           startPoint: .topLeading, endPoint: .bottomTrailing),
            lineWidth: contrast == .increased ? 1.5 : 1
        )
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}
