import com.expensetracker.app.data.*
import com.expensetracker.app.sms.Categorizer
import java.util.Calendar
fun main(){
 val now=Calendar.getInstance().apply { clear(); set(2026,10,29,9,0) }.timeInMillis
 fun tx(a:Double,t:Long=now,transfer:Boolean=false)=Transaction(source="x",amount=a,currency="BHD",amountBhd=a,merchant="x",category="OTHER",balanceAfter=null,rawMessage="",timestampMillis=t,isTransfer=transfer)
 val all=listOf(tx(300.0),tx(100.0,transfer=true),tx(900.0,now+86400000),tx(80.0,now-40L*86400000))
 val b=Stats.budgetStatus(all,500.0,false,now)
 check(b.spent==300.0 && b.remaining==200.0 && b.excluded==100.0 && b.percentUsed==60.0)
 check(Stats.dailyCumulative(all,false,now).last()==b.spent)
 check(Stats.budgetStatus(all,500.0,true,now).spent==400.0)
 val w=Stats.weeklyWindows(now); check(w[0].second==now-9*3600000L); check(w[0].first==w[1].second)
 check(Categorizer.categorize("Garage ABC",false,listOf(CategoryRule(name="Car",keyword="garage"),CategoryRule(name="Repair",keyword="Garage ABC",exact=true)))=="Repair")
 println("PASS: budget, exclusions, future dates, weekly boundaries, rule priority")
}
