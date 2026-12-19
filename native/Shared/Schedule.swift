import Foundation

enum GroupChoice: String, CaseIterable, Identifiable {
    case A, B
    var id: String { rawValue }
}
struct Lesson: Identifiable, Hashable {
    let day: Int
    let start: Int
    let end: Int
    let name: String
    let room: String
    var isBreak = false
    var id: String { "\(day)-\(start)-\(isBreak)" }
    var shortName: String {
        let map = ["Біологія і екологія":"Біологія","Фізика і астрономія":"Фізика","Українська мова":"Укр. мова","Українська література":"Укр. літ.","Радіоелектроніка та основи телебачення":"Радіоел.","Іноземна мова":"Іноз. мова","Громадянська освіта":"Громад. осв.","Фізична культура":"Фізкультура","Історія України":"Іст. України","Електротехніка":"Електротех.","Технологія обслуговування та ремонту РТА":"ТО та РТА","Виробниче навчання":"Виробн. навч."]
        return map[name] ?? name
    }
    var range: String { "\(Schedule.clock(start))–\(Schedule.clock(end))" }
}
enum Schedule {
    static let standard: [Lesson] = [
        Lesson(day: 1, start: 480, end: 525, name: "Охорона праці", room: "406"),
        Lesson(day: 1, start: 530, end: 575, name: "Біологія і екологія", room: "405"),
        Lesson(day: 1, start: 580, end: 625, name: "Фізика і астрономія", room: "301"),
        Lesson(day: 1, start: 630, end: 675, name: "Українська мова", room: "401/406"),
        Lesson(day: 1, start: 680, end: 725, name: "Математика", room: "402"),
        Lesson(day: 1, start: 750, end: 795, name: "Фізична культура", room: ""),
        Lesson(day: 1, start: 800, end: 845, name: "Українська література", room: "401"),
        Lesson(day: 2, start: 480, end: 525, name: "Математика", room: "402"),
        Lesson(day: 2, start: 530, end: 575, name: "Електротехніка", room: "406"),
        Lesson(day: 2, start: 580, end: 625, name: "Радіоелектроніка та основи телебачення", room: "205"),
        Lesson(day: 2, start: 630, end: 675, name: "Іноземна мова", room: "101/406"),
        Lesson(day: 2, start: 680, end: 725, name: "Громадянська освіта", room: "403"),
        Lesson(day: 2, start: 750, end: 795, name: "Фізична культура", room: ""),
        Lesson(day: 2, start: 800, end: 845, name: "Фізика і астрономія", room: "301"),
        Lesson(day: 4, start: 480, end: 525, name: "Електротехніка", room: "406"),
        Lesson(day: 4, start: 530, end: 575, name: "Географія", room: "405"),
        Lesson(day: 4, start: 580, end: 625, name: "Історія України", room: "403"),
        Lesson(day: 4, start: 630, end: 675, name: "Радіоелектроніка та основи телебачення", room: "205"),
        Lesson(day: 4, start: 680, end: 725, name: "Українська мова", room: "401/406"),
        Lesson(day: 4, start: 750, end: 795, name: "Хімія", room: "405"),
        Lesson(day: 4, start: 800, end: 845, name: "Іноземна мова", room: "101/406"),
        Lesson(day: 5, start: 480, end: 525, name: "Технологія обслуговування та ремонту РТА", room: "25"),
        Lesson(day: 5, start: 530, end: 575, name: "Технологія обслуговування та ремонту РТА", room: "25"),
        Lesson(day: 5, start: 580, end: 625, name: "Фізична культура", room: ""),
        Lesson(day: 5, start: 630, end: 675, name: "Громадянська освіта", room: "403"),
        Lesson(day: 5, start: 680, end: 725, name: "Математика", room: "402"),
        Lesson(day: 5, start: 750, end: 795, name: "Технологія обслуговування та ремонту РТА", room: "25"),
        Lesson(day: 5, start: 800, end: 845, name: "Фізика і астрономія", room: "301"),
    ]
    static let times = [(480,525),(530,575),(580,625),(630,675),(680,725),(750,795),(800,845),(850,895),(900,945),(950,995),(1000,1045),(1050,1095)]
    static func clock(_ value: Int) -> String { String(format: "%02d:%02d", value/60, value%60) }
    static func at(_ date: Date, _ minutes: Int) -> Date {
        Calendar.current.date(bySettingHour: minutes/60, minute: minutes%60, second: 0, of: date) ?? date
    }
    static func day(_ date: Date, group: GroupChoice) -> [Lesson] {
        let weekday = (Calendar.current.component(.weekday, from: date)+5)%7+1
        let lessons: [Lesson]
        if weekday == 3 {
            let offset = group == .B ? 6 : 0
            lessons = times[offset..<(offset+6)].map { Lesson(day: 3, start: $0.0, end: $0.1, name: "Виробниче навчання", room: "25") }
        } else { lessons = standard.filter { $0.day == weekday } }
        var result: [Lesson] = []
        for lesson in lessons {
            if let previous = result.last, previous.end < lesson.start {
                result.append(Lesson(day: weekday,start: previous.end,end: lesson.start,name: "Перерва",room: "",isBreak: true))
            }
            result.append(lesson)
        }
        return result
    }
    static func remaining(_ date: Date, group: GroupChoice) -> [Lesson] {
        day(date, group: group).filter { at(date,$0.end) > date }
    }
}
