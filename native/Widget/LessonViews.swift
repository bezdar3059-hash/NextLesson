import SwiftUI

struct CurrentLessonView: View {
    let lesson: Lesson?
    let date: Date
    let hasLessons: Bool
    var body: some View {
        VStack(alignment: .leading, spacing: 3) {
            if let lesson {
                Text(lesson.isBreak ? "Перерва між уроками" : lesson.shortName)
                    .font(.system(size: lesson.isBreak ? 16 : 20, weight: .bold))
                    .foregroundStyle(lesson.isBreak ? Color.mintLesson : .white)
                    .lineLimit(2).minimumScaleFactor(0.65)
                if date >= Schedule.at(date,lesson.start) {
                    Text(lesson.isBreak ? "До уроку" : "До кінця уроку")
                        .font(.system(size: 10)).foregroundStyle(Color.mutedLesson)
                    Text(timerInterval: Schedule.at(date,lesson.start)...Schedule.at(date,lesson.end), countsDown: true, showsHours: false)
                        .font(.system(size: 23, weight: .bold)).monospacedDigit()
                        .foregroundStyle(.white).lineLimit(1).minimumScaleFactor(0.65)
                } else {
                    Text("Початок о " + Schedule.clock(lesson.start))
                        .font(.system(size: 11)).foregroundStyle(Color.mutedLesson)
                    Text(lesson.range).font(.system(size: 15,weight: .semibold)).foregroundStyle(.white).lineLimit(1).minimumScaleFactor(0.65)
                }
                if !lesson.room.isEmpty {
                    Text("Каб. " + lesson.room).font(.system(size: 10)).foregroundStyle(Color.mutedLesson).lineLimit(1).minimumScaleFactor(0.65)
                }
            } else {
                Text(hasLessons ? "Уроки завершено" : "Немає уроків")
                    .font(.system(size: 18,weight: .bold)).foregroundStyle(.white).lineLimit(2).minimumScaleFactor(0.65)
                Text(hasLessons ? "На сьогодні все" : "Сьогодні вихідний")
                    .font(.system(size: 11)).foregroundStyle(Color.mutedLesson)
            }
        }.frame(maxWidth: .infinity, alignment: .leading)
    }
}
struct UpcomingLessonView: View {
    let lesson: Lesson
    var body: some View {
        HStack(spacing: 3) {
            if lesson.isBreak {
                Text("Перерва - \(lesson.end-lesson.start) хв").font(.system(size: 11,weight: .semibold)).foregroundStyle(Color.mintLesson).lineLimit(1).minimumScaleFactor(0.7)
                Spacer(minLength: 0)
            } else {
                Text(lesson.shortName).font(.system(size: 12,weight: .semibold)).foregroundStyle(.white).lineLimit(1).minimumScaleFactor(0.6)
                Spacer(minLength: 1)
                VStack(alignment: .trailing,spacing: 1) {
                    Text(lesson.range).font(.system(size: 10)).monospacedDigit().lineLimit(1).minimumScaleFactor(0.75)
                    if !lesson.room.isEmpty { Text("Каб. " + lesson.room).font(.system(size: 9)).lineLimit(1).minimumScaleFactor(0.7) }
                }.foregroundStyle(Color.mutedLesson).fixedSize(horizontal: true,vertical: false)
            }
        }
    }
}
