import SwiftUI

@main
struct NextLessonApp: App {
    var body: some Scene {
        WindowGroup { ContentView() }
    }
}

struct ContentView: View {
    @AppStorage("group") private var group = "A"
    @State private var showHelp = false

    var body: some View {
        ZStack {
            LessonBackdrop().ignoresSafeArea()
            // Boundaries are on whole minutes. The system timer text ticks independently.
            TimelineView(.everyMinute) { timeline in
                #if DEBUG && targetEnvironment(simulator)
                if ProcessInfo.processInfo.arguments.contains("-previewMonday"),
                   let monday = Calendar.current.date(from: DateComponents(year: 2026, month: 12, day: 14, hour: 7)) {
                    dayView(monday)
                } else {
                    dayView(timeline.date)
                }
                #else
                dayView(timeline.date)
                #endif
            }
        }
        .alert("Віджет NextLesson", isPresented: $showHelp) {
            Button("OK", role: .cancel) {}
        } message: {
            Text("Затисни головний екран, натисни «Змінити» або «+» і додай віджет NextLesson. Вибери свою підгрупу в налаштуваннях віджета. У застосунку й віджеті вона задається окремо.")
        }
    }

    private func dayView(_ date: Date) -> some View {
        let all = Schedule.day(date, group: GroupChoice(rawValue: group) ?? .A)
        let current = all.first { Schedule.at(date, $0.end) > date }
        let day = date.formatted(.dateTime.weekday(.wide).day().month(.wide)
            .locale(Locale(identifier: "uk_UA")))
        return ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Рб-61").font(.largeTitle.bold())
                        Text(day.prefix(1).uppercased() + String(day.dropFirst()))
                            .font(.subheadline.weight(.medium)).foregroundStyle(.secondary)
                    }
                    Spacer()
                    Button { showHelp = true } label: {
                        Image(systemName: "square.grid.2x2")
                            .font(.title3.weight(.medium))
                            .frame(width: 48, height: 48)
                            .glassPanel(radius: 24)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("Як додати віджет")
                }
                GroupSelector(selection: $group)
                LessonSummary(lesson: current, date: date, hasLessons: !all.isEmpty)

                if !all.isEmpty {
                    Text("Розклад на сьогодні").font(.title3.bold()).padding(.top, 6)
                    VStack(spacing: 0) {
                        ForEach(all) { lesson in
                            let active = current == lesson && date >= Schedule.at(date, lesson.start)
                            LessonRow(lesson: lesson, active: active)
                                .foregroundStyle(Schedule.at(date, lesson.end) <= date
                                                 ? Color.secondary : Color.primary)
                        }
                    }
                    .padding(8)
                    .glassPanel()
                }
            }
            .padding(.horizontal, 18)
            .padding(.vertical, 14)
        }
    }
}

private struct LessonSummary: View {
    let lesson: Lesson?
    let date: Date
    let hasLessons: Bool
    @Environment(\.colorScheme) private var scheme

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            if let lesson {
                let start = Schedule.at(date, lesson.start)
                let end = Schedule.at(date, lesson.end)
                let active = date >= start
                HStack {
                    Label(active ? "Зараз" : "Далі", systemImage: active ? "waveform" : "clock")
                        .foregroundStyle(scheme == .dark ? Color.mintLesson : Color.midnight)
                    Spacer()
                    Text(lesson.range).monospacedDigit()
                }
                .font(.subheadline.weight(.semibold))
                Text(lesson.isBreak ? "Перерва між уроками" : lesson.name)
                    .font(.title2.bold()).fixedSize(horizontal: false, vertical: true)
                if !lesson.room.isEmpty {
                    Label("Каб. " + lesson.room, systemImage: "door.left.hand.open")
                        .font(.subheadline.weight(.medium))
                }
                if active {
                    ProgressView(timerInterval: start...end, countsDown: false)
                        .tint(scheme == .dark ? Color.mintLesson : Color.teal)
                        .labelsHidden()
                    HStack {
                        Text(lesson.isBreak ? "До уроку" : "До кінця уроку")
                            .font(.subheadline.weight(.medium)).fixedSize(horizontal: false, vertical: true)
                        Text(timerInterval: start...end, countsDown: true, showsHours: false)
                            .font(.title.bold()).monospacedDigit().multilineTextAlignment(.trailing)
                            .lineLimit(1).minimumScaleFactor(0.65)
                            .frame(maxWidth: .infinity, alignment: .trailing)
                    }
                }
            } else {
                Image(systemName: hasLessons ? "checkmark.circle" : "sun.max")
                    .font(.largeTitle).accessibilityHidden(true)
                Text(hasLessons ? "Уроки завершено" : "Сьогодні вихідний").font(.title2.bold())
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(20)
        .glassPanel(radius: 28, highlighted: true)
    }
}

private struct LessonRow: View {
    let lesson: Lesson
    let active: Bool
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let layout = typeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: 4))
            : AnyLayout(HStackLayout(spacing: 10))
        layout {
            VStack(alignment: .leading, spacing: 3) {
                if lesson.isBreak {
                    Label("Перерва · \(lesson.end - lesson.start) хв", systemImage: "cup.and.saucer")
                        .font(.footnote.weight(.medium))
                } else {
                    Text(lesson.name).font(.subheadline.weight(.semibold))
                        .fixedSize(horizontal: false, vertical: true)
                    if !lesson.room.isEmpty {
                        Text("Каб. " + lesson.room).font(.caption)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Text(lesson.range).font(.caption.weight(.medium)).monospacedDigit().fixedSize()
        }
        .padding(.horizontal, 12)
        .padding(.vertical, lesson.isBreak ? 8 : 12)
        .background {
            if active {
                RoundedRectangle(cornerRadius: 18).fill(Color.teal.opacity(0.24))
                    .overlay(GlassRim(shape: RoundedRectangle(cornerRadius: 18)))
            }
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(active ? .isSelected : [])
    }
}
