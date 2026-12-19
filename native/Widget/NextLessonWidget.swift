import WidgetKit
import SwiftUI
import AppIntents

enum WidgetGroup: String, AppEnum {
    case A, B
    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Підгрупа"
    static var caseDisplayRepresentations: [WidgetGroup: DisplayRepresentation] = [.A: "Підгрупа А", .B: "Підгрупа Б"]
}
struct LessonIntent: WidgetConfigurationIntent {
    static var title: LocalizedStringResource = "Розклад Рб-61"
    static var description = IntentDescription("Обери підгрупу.")
    @Parameter(title: "Підгрупа", default: .A) var group: WidgetGroup
}
struct LessonEntry: TimelineEntry {
    let date: Date
    let group: GroupChoice
}
struct Provider: AppIntentTimelineProvider {
    func placeholder(in context: Context) -> LessonEntry { LessonEntry(date: .now, group: .A) }
    func snapshot(for configuration: LessonIntent, in context: Context) async -> LessonEntry {
        LessonEntry(date: .now, group: configuration.group == .B ? .B : .A)
    }
    func timeline(for configuration: LessonIntent, in context: Context) async -> Timeline<LessonEntry> {
        let now = Date()
        let group: GroupChoice = configuration.group == .B ? .B : .A
        let calendar = Calendar.current
        var dates: Set<Date> = [now]
        for offset in 0...2 {
            guard let day = calendar.date(byAdding: .day, value: offset, to: calendar.startOfDay(for: now)) else { continue }
            if day > now { dates.insert(day) }
            for slot in Schedule.day(day,group: group) {
                for minute in [slot.start,slot.end] {
                    let boundary = Schedule.at(day,minute)
                    if boundary > now { dates.insert(boundary) }
                }
            }
        }
        let entries = dates.sorted().map { LessonEntry(date: $0, group: group) }
        return Timeline(entries: entries, policy: .atEnd)
    }
}
struct NextLessonWidgetView: View {
    var entry: LessonEntry
    @Environment(\.widgetFamily) private var family
    var body: some View {
        let rows = Schedule.remaining(entry.date,group: entry.group)
        VStack(alignment: .leading,spacing: 4) {
            HStack {
                Image(systemName: "arrow.up.right").font(.system(size: 13,weight: .semibold)).foregroundStyle(.white)
                Spacer(minLength: 0)
            }
            HStack(alignment: .center,spacing: 8) {
                CurrentLessonView(lesson: rows.first,date: entry.date,hasLessons: !Schedule.day(entry.date,group: entry.group).isEmpty)
                    .frame(maxWidth: family == .systemSmall ? .infinity : 112)
                if family != .systemSmall {
                    Capsule().fill(LinearGradient(colors: [.clear, .white.opacity(0.65), .clear],
                                                  startPoint: .top, endPoint: .bottom))
                        .frame(width: 1)
                    VStack(alignment: .leading,spacing: 5) {
                        ForEach(Array(rows.dropFirst().prefix(family == .systemLarge ? 11 : 4))) { row in
                            UpcomingLessonView(lesson: row)
                        }
                        if rows.count <= 1 {
                            Text("Більше уроків немає").font(.caption).foregroundStyle(Color.mutedLesson)
                        }
                    }.frame(maxWidth: .infinity, alignment: .leading)
                }
            }.frame(maxHeight: .infinity)
        }
        .widgetURL(URL(string: "nextlesson://open"))
        .containerBackground(for: .widget) {
            ZStack {
                LessonBackdrop(compact: true)
                LinearGradient(colors: [.white.opacity(0.10), .midnight.opacity(0.32),
                                        .midnight.opacity(0.16)],
                               startPoint: .topLeading, endPoint: .bottomTrailing)
                GlassRim(shape: ContainerRelativeShape())
            }
        }
    }
}
@main struct NextLessonWidget: Widget {
    var body: some WidgetConfiguration {
        AppIntentConfiguration(kind: "NextLessonWidget", intent: LessonIntent.self, provider: Provider()) { entry in
            NextLessonWidgetView(entry: entry)
        }
        .configurationDisplayName("NextLesson")
        .description("Уроки, перерви, кабінети та таймер.")
        .supportedFamilies([.systemSmall,.systemMedium,.systemLarge])
    }
}
