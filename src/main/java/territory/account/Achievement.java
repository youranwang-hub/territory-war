package territory.account;

public enum Achievement {
    FIRST_MATCH("初出茅庐","完成首场有效联机对局"),
    FIRST_WIN("初战告捷","赢得首场联机对局"),
    VETERAN("久经沙场","完成十场有效联机对局"),
    CONQUEROR("领地征服者","有效对局结束时占据至少 50% 可通行格"),
    CUTTER("轨迹猎手","累计击杀敌方至少一次"),
    TACTICIAN("战术达人","有效对局累计成功释放十次技能");
    private final String title,description;
    Achievement(String title,String description){this.title=title;this.description=description;}
    public String title(){return title;}
    public String description(){return description;}
}
