package territory.account;
/** Cumulative EXP; no exchange with coins, Energy or ELO. */
public final class ProgressionService {
 private ProgressionService(){}
 public static long threshold(int level){long n=level-1L;if(n<0)throw new IllegalArgumentException("Level");return Math.addExact(Math.multiplyExact(n,EconomyService.number("level.base")),Math.multiplyExact(Math.multiplyExact(n,n-1)/2,EconomyService.number("level.step")));}
 public static int level(long exp){if(exp<0||exp>EconomyService.LIMIT)throw new IllegalArgumentException("EXP");int lo=1,hi=Integer.MAX_VALUE-1;while(lo<hi){int mid=lo+(hi-lo+1)/2;boolean fits;try{fits=threshold(mid)<=exp;}catch(ArithmeticException overflow){fits=false;}if(fits)lo=mid;else hi=mid-1;}return lo;}
 public static long current(long exp){return exp-threshold(level(exp));}
 public static long needed(long exp){int level=level(exp);return threshold(level+1)-threshold(level);}
}
