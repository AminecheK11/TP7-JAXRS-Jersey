Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force target/http | Out-Null
$ErrorActionPreference='Stop'
$uri='http://127.0.0.1:8082/banque/comptes'
function Test-CompteHttp($file,$method,$path,$mime,$status,$data=''){
    $options=@('-sS','-i','-X',$method,'-H',"Accept: $mime")
    if($data){
        $data | Set-Content target/http/body.txt -Encoding utf8NoBOM
        $options+=@('-H',"Content-Type: $mime",'--data-binary','@target/http/body.txt')
    }
    $lines=curl.exe @options "$uri$path"
    $lines[0]
    if($lines[0] -notmatch "HTTP/1.1 $status"){throw "$file $lines"}
    $details=@("$method $uri$path","Accept: $mime")
    if($data){$details+="Content-Type: $mime";$details+=$data}
    ($details+@('')+$lines) |Set-Content "target/http/$file.txt"
}
$j='application/json'
$x='application/xml'
Test-CompteHttp 05-liste GET '' $j 200
Test-CompteHttp 06-detail GET '/1' $j 200
Test-CompteHttp 07-post POST '' $j 200 '{"solde":5000,"dateCreation":"2024-10-30","type":"EPARGNE"}'
$id=((Get-Content target/http/07-post.txt -Tail 1)|ConvertFrom-Json).id
if(!$id){throw 'Identifiant absent'}
Test-CompteHttp 08-put PUT "/$id" $j 200 '{"solde":6250,"dateCreation":"2024-10-30","type":"COURANT"}'
if((Invoke-RestMethod "$uri/$id").solde -ne 6250){throw 'PUT'}
Test-CompteHttp 09-delete DELETE "/$id" $j 204
Test-CompteHttp 10-introuvable GET "/$id" $j 404
Test-CompteHttp 11-xml GET '' $x 200
Test-CompteHttp 12-compte GET '/1' $x 200
$data='<compte><solde>1500</solde><dateCreation>2024-10-30</dateCreation><type>COURANT</type></compte>'
Test-CompteHttp 13-ajout POST '' $x 200 $data
$xmlId=([xml](Get-Content target/http/13-ajout.txt -Tail 1)).compte.id
if(!$xmlId){throw 'Identifiant XML absent'}
Test-CompteHttp 14-modification PUT "/$xmlId" $x 200 ($data.Replace('1500','2200').Replace('COURANT','EPARGNE'))
if((Invoke-RestMethod "$uri/$xmlId").solde -ne 2200){throw 'PUT XML'}
Test-CompteHttp 15-suppression DELETE "/$xmlId" $x 204
Test-CompteHttp check GET "/$xmlId" $x 404
if((Invoke-RestMethod $uri).Count -ne 3){throw 'Nombre final incorrect'}
Test-CompteHttp bad POST '' $j 400 '{}'
Test-CompteHttp format GET '' 'text/plain' 406
Test-CompteHttp media POST '' 'text/plain' 415 'test'
Get-Content target/http/bad.txt,target/http/format.txt,target/http/media.txt|Where-Object {$_ -match '^(POST|GET|HTTP|Accept:|Content-Type: text/plain)'} |Set-Content target/http/16-erreurs.txt

