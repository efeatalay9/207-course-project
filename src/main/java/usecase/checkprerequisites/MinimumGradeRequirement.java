package usecase.checkprerequisites;

/** Checks one completed-course requirement with a minimum grade. */
public final class MinimumGradeRequirement {
  public static final class Result {
    public static final String MET = "MET";
    public static final String NOT_MET = "NOT_MET";
    public static final String NEEDS_REVIEW = "NEEDS_REVIEW";

    private Result() {
    }
  }

  private final String courseCode;
  private final Double minimumGrade;

  public MinimumGradeRequirement(String courseCode, Double minimumGrade) {
    this.courseCode = courseCode;
    this.minimumGrade = minimumGrade;
  }

  public String check(CheckPrerequisitesRequest request) {
    if (!request.completedCourses.contains(courseCode)) {
      if (request.completeHistory) {
        return Result.NOT_MET;
      }
      return Result.NEEDS_REVIEW;
    }

    Double grade = request.grades.get(courseCode);
    if (grade == null) {
      return Result.NEEDS_REVIEW;
    }

    if (grade.compareTo(minimumGrade) >= 0) {
      return Result.MET;
    }
    return Result.NOT_MET;
  }
}