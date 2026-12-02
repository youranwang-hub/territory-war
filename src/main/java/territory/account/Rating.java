package territory.account;

public final class Rating {
    private Rating(){}
    public static int delta(int own,int opponent,double score){
        return (int)Math.round(32*(score-1/(1+Math.pow(10,(opponent-own)/400.0))));
    }
    public static String rank(int rating){return rating<1000?"青铜":rating<1200?"白银":rating<1400?"黄金":rating<1600?"铂金":rating<1800?"钻石":"王者";}
}
