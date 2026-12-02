package territory.analysis;

import territory.account.*;
import territory.account.AccountData.*;
import territory.client.AudioController;
import territory.core.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public final class AnalysisTest {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    public static MatchReport example(){
        GameEngine g=new GameEngine(new Random(4));BattleCollector collector=new BattleCollector();g.addObserver(collector);
        g.blue().request(Direction.RIGHT);g.update(4.0/6);g.blue().request(Direction.DOWN);g.update(3.0/6);g.blue().request(Direction.LEFT);g.update(4.0/6);g.blue().request(Direction.UP);g.update(3.0/6);
        g.cast(Owner.BLUE,0);g.update(1);
        var analysis=collector.snapshot(2384);
        return new MatchReport("scripted-test-match","2026-11-30T08:30:00Z","BlueDemo","OrangeDemo","好友房间","BLUE","自动化示例对局",180-g.remaining(),0,
            new MatchResult.Stats(g.map().count(Owner.BLUE),g.blue().deaths(),g.blue().kills(),g.blue().captures(),g.blue().casts()),
            new MatchResult.Stats(g.map().count(Owner.ORANGE),g.orange().deaths(),g.orange().kills(),g.orange().captures(),g.orange().casts()),analysis);
    }
    public static void main(String[] args)throws Exception{
        MatchReport report=example();BattleAnalysis a=report.analysis();
        check(a.samples().size()>=4&&a.samples().get(0).time()==0,"One-second territory samples include initial state");
        check(a.events().stream().anyMatch(e->e.type().equals("CAPTURE")),"Capture event collected");
        check(a.events().stream().anyMatch(e->e.type().equals("SKILL")),"Successful skill event collected");
        GameEngine retreat=new GameEngine();retreat.equip(Owner.BLUE,SkillType.RETREAT,SkillType.SHIELD);BattleCollector retreatCollector=new BattleCollector();retreat.addObserver(retreatCollector);retreat.update(20);
        int spawnBefore=retreatCollector.snapshot(2384).blueHeat().get(20*60+5);boolean didRetreat=retreat.cast(Owner.BLUE,0);
        check(a.blueHeat().stream().mapToInt(Integer::intValue).sum()>15&&didRetreat&&retreatCollector.snapshot(2384).blueHeat().get(20*60+5)==spawnBefore+1,"Heat records actual arrivals including retreat teleport");
        check(a.equals(AnalysisWire.decode(AnalysisWire.encode(a))),"Analysis bounded codec round-trip");
        Path folder=Files.createTempDirectory("territory-analysis-");var repo=new SqliteAccountRepository(folder.resolve("test.db"));
        char[] secret="Analysis-test-Secret!".toCharArray();User blue=repo.register("BlueDemo",secret),orange=repo.register("OrangeDemo",secret),other=repo.register("OtherUser",secret);Arrays.fill(secret,'\0');
        MatchResult match=new MatchResult(report.id(),blue.id(),orange.id(),false,MatchResult.Outcome.BLUE,report.reason(),report.endedAt(),report.duration(),2384,report.blue(),report.orange());
        repo.saveMatch(match,a);check(repo.report(blue.id(),report.id()).analysis().equals(a),"Analysis persists with match");
        check(repo.report(orange.id(),report.id()).ownSeat()==1,"Opponent report uses its own perspective");
        try{repo.report(other.id(),report.id());throw new AssertionError("Report leaked to unrelated user");}catch(IllegalArgumentException expected){checks++;}
        repo.saveMatch(new MatchResult("legacy",blue.id(),orange.id(),false,MatchResult.Outcome.DRAW,"旧记录",Instant.now().toString(),180,2384,match.blue(),match.orange()));
        try{repo.report(blue.id(),"legacy");throw new AssertionError("Missing legacy data fabricated");}catch(IllegalArgumentException expected){checks++;}
        Path output=Path.of("build/export-check");Files.createDirectories(output);
        ReportFiles.word(output.resolve("battle.docx"),report);ReportFiles.pdf(output.resolve("battle.pdf"),report);
        Dashboard dashboard=new Dashboard(repo.profile(blue.id()),repo.history(blue.id()),repo.leaderboard());ReportFiles.excel(output.resolve("history.xlsx"),dashboard);
        check(ReportFiles.read(output.resolve("battle.docx")).contains("领地争夺战"),"DOCX exports and reads Chinese");
        check(ReportFiles.read(output.resolve("battle.pdf")).contains("BlueDemo"),"PDF exports embedded font and readable text");
        check(ReportFiles.read(output.resolve("history.xlsx")).contains("BlueDemo")&&ReportFiles.read(output.resolve("history.xlsx")).contains("OrangeDemo"),"XLSX exports and reads rows");
        try{Files.writeString(output.resolve("unknown.txt"),"abc");ReportFiles.read(output.resolve("unknown.txt"));throw new AssertionError("Unsupported file accepted");}catch(java.io.IOException expected){checks++;}
        byte[] music=AudioController.pcm(true);check(music.length==22050*8*2,"Original PCM has expected duration and format");
        AudioController.writeMusic(output.resolve("original-music.wav").toFile());check(Files.size(output.resolve("original-music.wav"))>music.length,"WAV has header and sample data");
        javax.imageio.ImageIO.write(BattleCharts.trend(report,1000,430),"png",output.resolve("trend.png").toFile());
        javax.imageio.ImageIO.write(BattleCharts.heats(report,1000,430),"png",output.resolve("heat.png").toFile());
        System.out.println("PASS: "+checks+" analysis/export/audio checks: collection, authorization, persistence, DOCX/PDF/XLSX read/write and PCM");
    }
}
