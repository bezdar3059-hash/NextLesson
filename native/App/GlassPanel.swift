import SwiftUI

struct GlassPanel: ViewModifier {
    var radius: CGFloat
    var highlighted: Bool
    @Environment(\.accessibilityReduceTransparency) private var solid
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.colorSchemeContrast) private var contrast
    @Environment(\.colorScheme) private var scheme

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        let opaque = solid || contrast == .increased
        content.background {
            ZStack {
                if opaque {
                    shape.fill(scheme == .dark ? Color.midnight : Color.white)
                } else {
                    shape.fill(.ultraThinMaterial)
                    shape.fill(LinearGradient(
                        colors: [.white.opacity(scheme == .dark ? 0.17 : 0.54), .clear,
                                 .white.opacity(0.10)],
                        startPoint: .topLeading, endPoint: .bottomTrailing
                    ))
                }
                if highlighted {
                    shape.fill(Color.teal.opacity(scheme == .dark ? 0.22 : 0.13))
                    if !opaque && !reduceMotion {
                        // The reflection glides over the summary as it scrolls past the light.
                        LinearGradient(colors: [.clear, .white.opacity(0.17), .clear],
                                       startPoint: .topLeading, endPoint: .bottomTrailing)
                            .visualEffect { reflection, proxy in
                                reflection.offset(x: (proxy.frame(in: .global).minY - 200) * 0.65)
                            }
                            .clipShape(shape)
                    }
                }
                GlassRim(shape: shape)
            }
            .shadow(color: .midnight.opacity(opaque ? 0 : 0.10), radius: 14, y: 7)
        }
    }
}

extension View {
    func glassPanel(radius: CGFloat = 26, highlighted: Bool = false) -> some View {
        modifier(GlassPanel(radius: radius, highlighted: highlighted))
    }
}

struct GroupSelector: View {
    @Binding var selection: String
    @Namespace private var lens
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        HStack(spacing: 0) {
            ForEach(GroupChoice.allCases) { choice in
                let selected = selection == choice.rawValue
                Button {
                    withAnimation(reduceMotion ? nil : .spring(duration: 0.38, bounce: 0.2)) {
                        selection = choice.rawValue
                    }
                } label: {
                    Text(choice == .A ? "Підгрупа А" : "Підгрупа Б")
                        .font(.subheadline.weight(selected ? .bold : .medium))
                        .frame(maxWidth: .infinity, minHeight: 44)
                        .contentShape(Capsule())
                        .background {
                            if selected {
                                Capsule()
                                    .fill(LinearGradient(colors: [.white, .mintLesson],
                                                         startPoint: .topLeading, endPoint: .bottomTrailing))
                                    .overlay(GlassRim(shape: Capsule()))
                                    .shadow(color: .midnight.opacity(0.18), radius: 5, y: 3)
                                    .matchedGeometryEffect(id: "selection", in: lens)
                            }
                        }
                }
                .buttonStyle(.plain)
                .foregroundStyle(selected ? Color.midnight : Color.primary)
                .accessibilityAddTraits(selected ? .isSelected : [])
            }
        }
        .padding(4)
        .glassPanel(radius: 32)
    }
}
